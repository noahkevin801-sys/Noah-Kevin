package com.allstarz.app.ui.stage3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.viewinterop.AndroidView
import com.allstarz.app.core.data.StageCatalogBundle
import com.allstarz.app.core.model.GraphicsSettingsState
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.model.StageElementInstance
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.LinkedHashMap
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

/**
 * 100% Native OpenGL ES 3.0 3D Engine for ALL STAGE.
 * - Real-time procedural 3D geometry for ALL 54 catalog elements with (pos, normal, uv) GPU VBOs
 * - Dedicated animated GLSL LED screens (ON/OFF pixel tile, brightness 0-200%, 8 live 60 FPS presets, scrolling Canvas custom text)
 * - Volumetric additive spotlight beams driven by real stage fixtures & beamMode (static, slow_sweep, strobe, synced)
 * - Per-element 3D motion animations (rotate_y, oscillate_y, slide_x, slide_z, tilt_x, pulse_light)
 * - Corrected 6 camera presets (Pano, Face, Arrière, Côté 90°, Dessus zénithal, Immersif fosse)
 */
enum class StageCameraPreset(val label: String, val yaw: Float, val pitch: Float, val distance: Float, val targetY: Float) {
    PANO("Pano", 32f, 24f, 27f, 2.2f),
    FACE("Face", 0f, 12f, 24f, 2.6f),
    BACK("Arrière", 180f, 14f, 24f, 2.6f),
    SIDE("Côté", 90f, 6f, 25f, 2.4f),
    TOP("Dessus", 0f, 89f, 32f, 0.2f),
    IMMERSIVE("Immersif", 6f, 5f, 11.5f, 2.8f)
}

internal data class MeshData(
    val vertexBuffer: FloatBuffer, // interleaved: x, y, z, nx, ny, nz, u, v (8 floats = 32 bytes)
    val vertexCount: Int
)

private data class GpuMesh(
    val vboId: Int,
    val vertexCount: Int
)

private data class StageMeshSet(
    val chassis: GpuMesh,
    val display: GpuMesh? = null
)

internal data class StageRenderSnapshot(
    val design: StageDesignState = StageDesignState(),
    val catalog: StageCatalogBundle = StageCatalogBundle(),
    val selectedId: String? = null,
    val graphics: GraphicsSettingsState = GraphicsSettingsState()
)

private const val VERT_STRIDE_FLOATS = 8
private const val VERT_STRIDE_BYTES = VERT_STRIDE_FLOATS * 4

internal class StageMeshBuilder {
    private val data = ArrayList<Float>(1024)

    fun isEmpty(): Boolean = data.isEmpty()

    private fun pushVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(u); data.add(v)
    }

    private fun pushTriUv(
        ax: Float, ay: Float, az: Float, au: Float, av: Float,
        bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
        cx: Float, cy: Float, cz: Float, cu: Float, cv: Float
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        pushVert(ax, ay, az, nx, ny, nz, au, av)
        pushVert(bx, by, bz, nx, ny, nz, bu, bv)
        pushVert(cx, cy, cz, nx, ny, nz, cu, cv)
    }

    fun pushQuadUv(
        ax: Float, ay: Float, az: Float, au: Float, av: Float,
        bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
        cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
        dx: Float, dy: Float, dz: Float, du: Float, dv: Float
    ) {
        pushTriUv(ax, ay, az, au, av, bx, by, bz, bu, bv, cx, cy, cz, cu, cv)
        pushTriUv(ax, ay, az, au, av, cx, cy, cz, cu, cv, dx, dy, dz, du, dv)
    }

    private fun pushTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ) = pushTriUv(ax, ay, az, 0f, 0f, bx, by, bz, 1f, 0f, cx, cy, cz, 0.5f, 1f)

    private fun pushQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float
    ) = pushQuadUv(
        ax, ay, az, 0f, 1f,
        bx, by, bz, 1f, 1f,
        cx, cy, cz, 1f, 0f,
        dx, dy, dz, 0f, 0f
    )

    fun addBox(cx: Float, cy: Float, cz: Float, w: Float, h: Float, d: Float) {
        val hw = w / 2f; val hh = h / 2f; val hd = d / 2f
        val x0 = cx - hw; val x1 = cx + hw
        val y0 = cy - hh; val y1 = cy + hh
        val z0 = cz - hd; val z1 = cz + hd
        // Front (+Z)
        pushQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1)
        // Back (-Z)
        pushQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0)
        // Right (+X)
        pushQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1)
        // Left (-X)
        pushQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0)
        // Top (+Y)
        pushQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0)
        // Bottom (-Y)
        pushQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1)
    }

    fun addCylinder(cx: Float, cy: Float, cz: Float, rTop: Float, rBot: Float, h: Float, segs: Int = 18) {
        val y0 = cy - h / 2f
        val y1 = cy + h / 2f
        for (i in 0 until segs) {
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs
            val a0 = u0 * 2f * PI.toFloat()
            val a1 = u1 * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = cx + c0 * rBot; val bz0 = cz + s0 * rBot
            val bx1 = cx + c1 * rBot; val bz1 = cz + s1 * rBot
            val tx0 = cx + c0 * rTop; val tz0 = cz + s0 * rTop
            val tx1 = cx + c1 * rTop; val tz1 = cz + s1 * rTop
            pushQuadUv(bx0, y0, bz0, u0, 1f, bx1, y0, bz1, u1, 1f, tx1, y1, tz1, u1, 0f, tx0, y1, tz0, u0, 0f)
            if (rTop > 0.01f) pushTri(cx, y1, cz, tx1, y1, tz1, tx0, y1, tz0)
            if (rBot > 0.01f) pushTri(cx, y0, cz, bx0, y0, bz0, bx1, y0, bz1)
        }
    }

    fun addRing(cx: Float, cy: Float, cz: Float, outerR: Float, innerR: Float, h: Float, segs: Int = 24) {
        val y0 = cy - h / 2f
        val y1 = cy + h / 2f
        for (i in 0 until segs) {
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs
            val a0 = u0 * 2f * PI.toFloat()
            val a1 = u1 * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val ox0 = cx + c0 * outerR; val oz0 = cz + s0 * outerR
            val ox1 = cx + c1 * outerR; val oz1 = cz + s1 * outerR
            val ix0 = cx + c0 * innerR; val iz0 = cz + s0 * innerR
            val ix1 = cx + c1 * innerR; val iz1 = cz + s1 * innerR
            pushQuadUv(ox0, y0, oz0, u0, 1f, ox1, y0, oz1, u1, 1f, ox1, y1, oz1, u1, 0f, ox0, y1, oz0, u0, 0f)
            pushQuadUv(ix1, y0, iz1, u1, 1f, ix0, y0, iz0, u0, 1f, ix0, y1, iz0, u0, 0f, ix1, y1, iz1, u1, 0f)
            pushQuad(ix0, y1, iz0, ox0, y1, oz0, ox1, y1, oz1, ix1, y1, iz1)
            pushQuad(ox0, y0, oz0, ix0, y0, iz0, ix1, y0, iz1, ox1, y0, oz1)
        }
    }

    fun addVerticalRing(cx: Float, cy: Float, cz: Float, radius: Float, tubeR: Float, depth: Float, segs: Int = 26) {
        val rOut = radius
        val rIn = (radius - tubeR).coerceAtLeast(0.05f)
        val z0 = cz - depth / 2f
        val z1 = cz + depth / 2f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val ox0 = cx + c0 * rOut; val oy0 = cy + s0 * rOut
            val ox1 = cx + c1 * rOut; val oy1 = cy + s1 * rOut
            val ix0 = cx + c0 * rIn; val iy0 = cy + s0 * rIn
            val ix1 = cx + c1 * rIn; val iy1 = cy + s1 * rIn
            pushQuad(ix0, iy0, z1, ox0, oy0, z1, ox1, oy1, z1, ix1, iy1, z1)
            pushQuad(ox0, oy0, z0, ix0, iy0, z0, ix1, iy1, z0, ox1, oy1, z0)
            pushQuad(ox0, oy0, z1, ox0, oy0, z0, ox1, oy1, z0, ox1, oy1, z1)
            pushQuad(ix0, iy0, z0, ix0, iy0, z1, ix1, iy1, z1, ix1, iy1, z0)
        }
    }

    fun addDiscFront(cx: Float, cy: Float, cz: Float, radius: Float, segs: Int = 32) {
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            pushTriUv(
                cx, cy, cz, 0.5f, 0.5f,
                cx + c0 * radius, cy + s0 * radius, cz, 0.5f + c0 * 0.5f, 0.5f - s0 * 0.5f,
                cx + c1 * radius, cy + s1 * radius, cz, 0.5f + c1 * 0.5f, 0.5f - s1 * 0.5f
            )
        }
    }

    fun addArch(cx: Float, cy: Float, cz: Float, width: Float, height: Float, depth: Float, thick: Float = 0.65f) {
        val halfSpan = width / 2f
        val legH = height * 0.55f
        val archR = halfSpan - thick / 2f
        val segs = 14
        addBox(cx - halfSpan + thick / 2f, cy - height / 2f + legH / 2f, cz, thick, legH, depth)
        addBox(cx + halfSpan - thick / 2f, cy - height / 2f + legH / 2f, cz, thick, legH, depth)
        val baseY = cy - height / 2f + legH
        val archH = height - legH
        for (i in 0 until segs) {
            val a0 = PI.toFloat() * (i.toFloat() / segs)
            val a1 = PI.toFloat() * ((i + 1).toFloat() / segs)
            val mx = cx + cos((a0 + a1) / 2f) * archR
            val my = baseY + sin((a0 + a1) / 2f) * (archH - thick / 2f)
            val segLen = hypot(
                (cos(a1) - cos(a0)) * archR,
                (sin(a1) - sin(a0)) * archH
            ) * 1.15f
            addBox(mx, my, cz, segLen.coerceAtLeast(thick), thick, depth)
        }
    }

    fun addCurvedScreenChassis(w: Float, h: Float, d: Float, segs: Int = 18) {
        val arc = w * 0.68f
        val halfH = h / 2f
        val curveDepth = d.coerceAtLeast(0.9f)
        val th = 0.24f
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs - 0.5f
            val t1 = (i + 1).toFloat() / segs - 0.5f
            val x0 = t0 * w; val z0 = (1f - 4f * t0 * t0) * curveDepth * -0.65f + curveDepth * 0.2f
            val x1 = t1 * w; val z1 = (1f - 4f * t1 * t1) * curveDepth * -0.65f + curveDepth * 0.2f
            pushQuad(x1, -halfH, z1 - th, x0, -halfH, z0 - th, x0, halfH, z0 - th, x1, halfH, z1 - th)
            pushQuad(x0, halfH, z0, x1, halfH, z1, x1, halfH, z1 - th, x0, halfH, z0 - th)
            pushQuad(x1, -halfH, z1, x0, -halfH, z0, x0, -halfH, z0 - th, x1, -halfH, z1 - th)
        }
        addBox(-arc * 0.55f, -halfH - 0.15f, -0.1f, 0.35f, 0.3f, 0.5f)
        addBox(arc * 0.55f, -halfH - 0.15f, -0.1f, 0.35f, 0.3f, 0.5f)
    }

    fun addCurvedScreenDisplay(w: Float, h: Float, d: Float, segs: Int = 18, uStart: Float = 0f, uEnd: Float = 1f) {
        val halfH = h / 2f - 0.08f
        val curveDepth = d.coerceAtLeast(0.9f)
        for (i in 0 until segs) {
            val f0 = i.toFloat() / segs
            val f1 = (i + 1).toFloat() / segs
            val t0 = f0 - 0.5f
            val t1 = f1 - 0.5f
            val x0 = t0 * (w - 0.12f); val z0 = (1f - 4f * t0 * t0) * curveDepth * -0.65f + curveDepth * 0.2f + 0.03f
            val x1 = t1 * (w - 0.12f); val z1 = (1f - 4f * t1 * t1) * curveDepth * -0.65f + curveDepth * 0.2f + 0.03f
            val u0 = uStart + (uEnd - uStart) * f0
            val u1 = uStart + (uEnd - uStart) * f1
            pushQuadUv(
                x0, -halfH, z0, u0, 1f,
                x1, -halfH, z1, u1, 1f,
                x1, halfH, z1, u1, 0f,
                x0, halfH, z0, u0, 0f
            )
        }
    }

    fun addRamp(w: Float, h: Float, d: Float) {
        val hw = w / 2f; val hh = h / 2f; val hd = d / 2f
        pushQuad(-hw, -hh, hd, hw, -hh, hd, hw, hh, -hd, -hw, hh, -hd)
        pushQuad(hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd)
        pushTri(-hw, -hh, hd, -hw, hh, -hd, -hw, -hh, -hd)
        pushTri(hw, -hh, hd, hw, -hh, -hd, hw, hh, -hd)
        pushQuad(-hw, -hh, -hd, hw, -hh, -hd, hw, -hh, hd, -hw, -hh, hd)
    }

    fun addStairs(w: Float, h: Float, d: Float, steps: Int = 5) {
        val stepH = h / steps
        val stepD = d / steps
        for (i in 0 until steps) {
            val curH = stepH * (i + 1)
            val cz = d / 2f - stepD * (i + 0.5f)
            addBox(0f, -h / 2f + curH / 2f, cz, w, curH, stepD)
        }
    }

    fun addCurvedStairs(w: Float, h: Float, d: Float, steps: Int = 7) {
        val stepH = h / steps
        for (i in 0 until steps) {
            val t = i.toFloat() / (steps - 1).coerceAtLeast(1)
            val angle = (t - 0.5f) * 1.15f
            val curH = stepH * (i + 1)
            val cx = sin(angle) * (w * 0.36f)
            val cz = cos(angle) * (d * 0.35f) - d * 0.1f
            addBox(cx, -h / 2f + curH / 2f, cz, w * 0.36f, curH, d * 0.24f)
        }
    }

    fun addTrussFrame(w: Float, h: Float, d: Float) {
        val col = (d * 0.72f).coerceIn(0.45f, 1.0f)
        addBox(-w / 2f + col / 2f, 0f, 0f, col, h, col)
        addBox(w / 2f - col / 2f, 0f, 0f, col, h, col)
        addBox(0f, h / 2f - col * 0.4f, 0f, w, col * 0.75f, col)
        addBox(0f, h / 2f - col * 1.35f, 0f, w - col * 1.4f, col * 0.28f, col * 0.65f)
        val struts = 7
        for (i in 1 until struts) {
            val sx = -w / 2f + (w / struts) * i
            addBox(sx, h / 2f - col * 0.9f, 0f, 0.22f, col * 0.9f, col * 0.55f)
        }
    }

    fun addTower(w: Float, h: Float, d: Float) {
        val leg = (w * 0.24f).coerceIn(0.18f, 0.45f)
        val ox = w / 2f - leg / 2f
        val oz = d / 2f - leg / 2f
        addBox(-ox, 0f, -oz, leg, h, leg)
        addBox(ox, 0f, -oz, leg, h, leg)
        addBox(-ox, 0f, oz, leg, h, leg)
        addBox(ox, 0f, oz, leg, h, leg)
        val rungs = 5
        for (r in 0..rungs) {
            val ry = -h / 2f + (h / rungs) * r
            addBox(0f, ry, -oz, w, leg * 0.55f, leg * 0.55f)
            addBox(0f, ry, oz, w, leg * 0.55f, leg * 0.55f)
        }
    }

    fun build(): MeshData {
        val arr = FloatArray(data.size) { data[it] }
        val buf = ByteBuffer.allocateDirect(arr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(arr)
        buf.position(0)
        return MeshData(buf, arr.size / VERT_STRIDE_FLOATS)
    }
}

/**
 * Maps every one of the 54 catalog shapes into distinct chassis + active LED display meshes.
 */
internal object StageGeometryCache {
    private val cache = HashMap<String, Pair<MeshData, MeshData?>>()

    fun clear() = cache.clear()

    fun getMeshes(shape: String, w: Float, h: Float, d: Float): Pair<MeshData, MeshData?> {
        val sw = w.coerceAtLeast(0.25f)
        val sh = h.coerceAtLeast(0.2f)
        val sd = d.coerceAtLeast(0.25f)
        val key = "${shape}_${(sw * 10).toInt()}_${(sh * 10).toInt()}_${(sd * 10).toInt()}"
        cache[key]?.let { return it }

        val chassis = StageMeshBuilder()
        val display = StageMeshBuilder()

        when (shape) {
            "runway_t" -> {
                chassis.addBox(0f, 0f, -sd * 0.1f, sw * 0.30f, sh, sd * 0.85f)
                chassis.addBox(0f, 0f, sd * 0.34f, sw, sh, sd * 0.28f)
            }
            "runway_cross" -> {
                chassis.addBox(0f, 0f, 0f, sw * 0.28f, sh, sd)
                chassis.addBox(0f, 0f, sd * 0.08f, sw, sh, sd * 0.28f)
            }
            "cylinder" -> chassis.addCylinder(0f, 0f, 0f, minOf(sw, sd) / 2f, minOf(sw, sd) / 2f, sh, 24)
            "polygon" -> chassis.addCylinder(0f, 0f, 0f, minOf(sw, sd) / 2f, minOf(sw, sd) / 2f, sh, 8)
            "multilevel" -> {
                chassis.addBox(0f, -sh * 0.26f, 0f, sw, sh * 0.48f, sd)
                chassis.addBox(0f, sh * 0.12f, -sd * 0.14f, sw * 0.72f, sh * 0.34f, sd * 0.62f)
                chassis.addBox(0f, sh * 0.38f, -sd * 0.22f, sw * 0.40f, sh * 0.24f, sd * 0.38f)
            }
            "ring_stage" -> {
                val r = minOf(sw, sd) / 2f
                chassis.addRing(0f, 0f, 0f, r, r * 0.56f, sh, 26)
                chassis.addCylinder(0f, 0f, 0f, r * 0.32f, r * 0.36f, sh * 1.15f, 20)
            }
            "moving_platform" -> {
                chassis.addCylinder(0f, -sh * 0.15f, 0f, minOf(sw, sd) * 0.48f, minOf(sw, sd) * 0.52f, sh * 0.6f, 20)
                chassis.addCylinder(0f, sh * 0.22f, 0f, minOf(sw, sd) * 0.42f, minOf(sw, sd) * 0.42f, sh * 0.4f, 20)
            }
            "stairs" -> chassis.addStairs(sw, sh, sd, 5)
            "stairs_curved" -> chassis.addCurvedStairs(sw, sh, sd, 7)
            "ramp" -> chassis.addRamp(sw, sh, sd)
            "truss" -> chassis.addTrussFrame(sw, sh, sd)
            "rig" -> {
                chassis.addBox(0f, 0f, -sd / 2f + 0.25f, sw, sh, 0.45f)
                chassis.addBox(0f, 0f, sd / 2f - 0.25f, sw, sh, 0.45f)
                for (i in -2..2) {
                    chassis.addBox(i * (sw / 5f), 0f, 0f, 0.3f, sh * 0.7f, sd)
                }
            }
            "tower", "light_tower" -> chassis.addTower(sw, sh, sd)
            "monumental_frame" -> {
                chassis.addBox(-sw * 0.44f, 0f, 0f, 2.0f, sh, sd)
                chassis.addBox(sw * 0.44f, 0f, 0f, 2.0f, sh, sd)
                chassis.addBox(0f, sh * 0.44f, 0f, sw, 1.8f, sd * 0.85f)
                chassis.addArch(0f, 0.2f, 0f, sw * 0.82f, sh * 0.88f, sd * 0.6f, 0.9f)
            }
            "screen", "screen_transparent", "panel_custom" -> {
                val depth = sd.coerceAtLeast(0.28f)
                chassis.addBox(0f, 0f, -0.02f, sw, sh, depth)
                val fz = depth / 2f + 0.02f
                val insetW = (sw - 0.16f).coerceAtLeast(0.2f) * 0.5f
                val insetH = (sh - 0.16f).coerceAtLeast(0.2f) * 0.5f
                display.pushQuadUv(
                    -insetW, -insetH, fz, 0f, 1f,
                    insetW, -insetH, fz, 1f, 1f,
                    insetW, insetH, fz, 1f, 0f,
                    -insetW, insetH, fz, 0f, 0f
                )
            }
            "backdrop", "drape" -> chassis.addBox(0f, 0f, 0f, sw, sh, sd.coerceAtLeast(0.28f))
            "screen_curved" -> {
                chassis.addCurvedScreenChassis(sw, sh, sd, 18)
                display.addCurvedScreenDisplay(sw, sh, sd, 18, 0f, 1f)
            }
            "screen_circle" -> {
                val radius = minOf(sw, sh) / 2f
                val depth = sd.coerceAtLeast(0.36f)
                chassis.addVerticalRing(0f, 0f, 0f, radius, radius * 0.16f, depth, 32)
                chassis.addBox(0f, 0f, -depth * 0.22f, radius * 1.45f, radius * 1.45f, depth * 0.4f)
                display.addDiscFront(0f, 0f, depth * 0.5f + 0.02f, radius * 0.88f, 32)
            }
            "screen_ring" -> {
                val r = minOf(sw, sd) / 2f
                val rIn = (r - 0.55f).coerceAtLeast(0.4f)
                chassis.addRing(0f, 0f, 0f, r, rIn, sh, 28)
                // Active LED cylinder band on outer & inner ring faces
                val y0 = -sh / 2f + 0.06f
                val y1 = sh / 2f - 0.06f
                val segs = 28
                for (i in 0 until segs) {
                    val u0 = i.toFloat() / segs
                    val u1 = (i + 1).toFloat() / segs
                    val a0 = u0 * 2f * PI.toFloat()
                    val a1 = u1 * 2f * PI.toFloat()
                    val c0 = cos(a0); val s0 = sin(a0)
                    val c1 = cos(a1); val s1 = sin(a1)
                    val ox0 = c0 * (r + 0.03f); val oz0 = s0 * (r + 0.03f)
                    val ox1 = c1 * (r + 0.03f); val oz1 = s1 * (r + 0.03f)
                    display.pushQuadUv(ox0, y0, oz0, u0, 1f, ox1, y0, oz1, u1, 1f, ox1, y1, oz1, u1, 0f, ox0, y1, oz0, u0, 0f)
                }
            }
            "screen_floor" -> {
                val fh = sh.coerceAtLeast(0.22f)
                chassis.addBox(0f, 0f, 0f, sw, fh, sd)
                val fy = fh / 2f + 0.02f
                val hw = (sw - 0.16f).coerceAtLeast(0.2f) * 0.5f
                val hd = (sd - 0.16f).coerceAtLeast(0.2f) * 0.5f
                display.pushQuadUv(
                    -hw, fy, hd, 0f, 1f,
                    hw, fy, hd, 1f, 1f,
                    hw, fy, -hd, 1f, 0f,
                    -hw, fy, -hd, 0f, 0f
                )
            }
            "screen_monumental" -> {
                chassis.addCurvedScreenChassis(sw, sh, sd.coerceAtLeast(1.8f), 18)
                chassis.addBox(-sw * 0.48f, 0f, -0.3f, 1.1f, sh * 1.04f, 0.9f)
                chassis.addBox(sw * 0.48f, 0f, -0.3f, 1.1f, sh * 1.04f, 0.9f)
                display.addCurvedScreenDisplay(sw * 0.94f, sh * 0.95f, sd.coerceAtLeast(1.8f), 18, 0f, 1f)
            }
            "spotlight", "followspot" -> {
                chassis.addBox(0f, sh * 0.25f, 0f, sw * 0.72f, sh * 0.24f, sd * 0.72f)
                chassis.addBox(-sw * 0.30f, -sh * 0.02f, 0f, sw * 0.12f, sh * 0.52f, sd * 0.24f)
                chassis.addBox(sw * 0.30f, -sh * 0.02f, 0f, sw * 0.12f, sh * 0.52f, sd * 0.24f)
                chassis.addCylinder(0f, -sh * 0.16f, 0f, sw * 0.24f, sw * 0.36f, sh * 0.58f, 14)
            }
            "light_bar", "trim_bar" ->
                chassis.addBox(0f, 0f, 0f, sw, sh.coerceAtLeast(0.25f), sd.coerceAtLeast(0.25f))
            "fx_beam", "volumetric" -> {
                chassis.addBox(0f, -sh * 0.22f, 0f, sw * 0.75f, sh * 0.35f, sd * 0.75f)
                chassis.addCylinder(0f, sh * 0.18f, 0f, sw * 0.34f, sw * 0.24f, sh * 0.48f, 14)
            }
            "fog" -> {
                chassis.addBox(0f, -sh * 0.15f, 0f, sw, sh * 0.7f, sd)
                chassis.addCylinder(0f, sh * 0.32f, 0f, sw * 0.22f, sw * 0.3f, sh * 0.28f, 10)
            }
            "arch" -> chassis.addArch(0f, 0f, 0f, sw, sh, sd, 0.72f)
            "speaker" -> {
                for (i in -2..2) {
                    chassis.addBox(0f, i * (sh / 5.2f), (2 - abs(i)) * 0.08f, sw, sh / 5.6f, sd * 0.88f)
                }
            }
            "monolith" -> chassis.addCylinder(0f, 0f, 0f, sw * 0.36f, sw * 0.56f, sh, 4)
            "geo_cube" -> chassis.addBox(0f, 0f, 0f, sw, sh, sd)
            "prism" -> chassis.addCylinder(0f, 0f, 0f, 0.05f, minOf(sw, sd) * 0.55f, sh, 6)
            "sculpture_ring" -> chassis.addVerticalRing(0f, 0f, 0f, minOf(sw, sh) / 2f, 0.55f, sd.coerceAtLeast(0.55f), 26)
            "sculpture_knot" -> {
                chassis.addVerticalRing(0f, 0f, 0f, minOf(sw, sh) * 0.36f, 0.42f, 0.45f, 20)
                chassis.addRing(0f, 0f, 0f, minOf(sw, sd) * 0.55f, minOf(sw, sd) * 0.34f, 0.45f, 20)
            }
            else -> chassis.addBox(0f, 0f, 0f, sw, sh, sd)
        }

        val cMesh = chassis.build()
        val dMesh = if (display.isEmpty()) null else display.build()
        return (cMesh to dMesh).also { cache[key] = it }
    }
}

private fun parseColorRgb(hex: String, fallback: Int = 0xFF38BDF8.toInt()): FloatArray {
    val c = runCatching { AndroidColor.parseColor(hex) }.getOrDefault(fallback)
    return floatArrayOf(
        AndroidColor.red(c) / 255f,
        AndroidColor.green(c) / 255f,
        AndroidColor.blue(c) / 255f
    )
}

private fun isLedScreenElement(el: StageElementInstance): Boolean {
    return el.category == "screen" ||
        el.shape.startsWith("screen") ||
        el.shape == "panel_custom" ||
        el.type.startsWith("led_")
}

private fun isLightFixtureElement(el: StageElementInstance): Boolean {
    return el.shape in setOf("spotlight", "followspot", "fx_beam", "volumetric", "light_bar", "light_tower") ||
        el.type in setOf(
            "spotlight", "spot_fixed", "followspot", "fx_beam", "fx_volumetric",
            "light_bar", "light_tower", "light_front", "light_side", "light_back"
        )
}

private fun presetIdToInt(preset: String): Int = when (preset) {
    "aurora_pulse" -> 0
    "neon_grid" -> 1
    "gold_monolith" -> 2
    "crimson_beat" -> 3
    "starfield" -> 4
    "eq_waves" -> 5
    "solar_eclipse" -> 6
    "clean_title" -> 7
    else -> 0
}

internal fun compileShaderProgram(vertexSrc: String, fragmentSrc: String): Int {
    fun compile(type: Int, src: String): Int {
        val sh = GLES30.glCreateShader(type)
        GLES30.glShaderSource(sh, src)
        GLES30.glCompileShader(sh)
        val status = IntArray(1)
        GLES30.glGetShaderiv(sh, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("AllStage3D", "Shader compile error: ${GLES30.glGetShaderInfoLog(sh)}")
            GLES30.glDeleteShader(sh)
            return 0
        }
        return sh
    }
    val vs = compile(GLES30.GL_VERTEX_SHADER, vertexSrc)
    val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
    if (vs == 0 || fs == 0) return 0
    val prog = GLES30.glCreateProgram()
    GLES30.glAttachShader(prog, vs)
    GLES30.glAttachShader(prog, fs)
    GLES30.glLinkProgram(prog)
    val linkStatus = IntArray(1)
    GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
    if (linkStatus[0] == 0) {
        Log.e("AllStage3D", "Program link error: ${GLES30.glGetProgramInfoLog(prog)}")
        GLES30.glDeleteProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return 0
    }
    GLES30.glDeleteShader(vs)
    GLES30.glDeleteShader(fs)
    return prog
}

private val STAGE_VERT_SHADER = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;
uniform mat4 uMVP;
uniform mat4 uModel;
out vec3 vNormal;
out vec3 vWorldPos;
out vec2 vUv;
void main() {
    vec4 world = uModel * vec4(aPos, 1.0);
    vWorldPos = world.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    gl_Position = uMVP * vec4(aPos, 1.0);
}
""".trimIndent()

private val STAGE_FRAG_SHADER = """#version 300 es
precision mediump float;
uniform vec3 uColor;
uniform vec3 uKeyColor;
uniform vec3 uAccentColor;
uniform vec3 uFogColor;
uniform vec3 uEyePos;
uniform float uEmissive;
uniform float uMetalness;
uniform float uAlpha;
uniform float uPulse;
uniform float uHighlight;
uniform float uFogDensity;
uniform float uExposure;
in vec3 vNormal;
in vec3 vWorldPos;
in vec2 vUv;
out vec4 fragColor;
void main() {
    vec3 N = normalize(vNormal);
    vec3 L1 = normalize(vec3(0.45, 0.85, 0.65));
    vec3 L2 = normalize(vec3(-0.6, 0.5, -0.4));
    vec3 V = normalize(uEyePos - vWorldPos);
    vec3 H1 = normalize(L1 + V);

    float diff1 = max(dot(N, L1), 0.0);
    float diff2 = max(dot(N, L2), 0.0);
    float topBoost = max(N.y, 0.0) * 0.22;
    float shininess = mix(14.0, 64.0, uMetalness);
    float spec = pow(max(dot(N, H1), 0.0), shininess) * mix(0.22, 1.0, uMetalness);
    float rim = pow(1.0 - max(dot(N, V), 0.0), 2.8) * 0.42;

    vec3 ambient = uColor * 0.42 + vec3(0.03, 0.04, 0.07) * (1.0 - clamp(uEmissive, 0.0, 1.0));
    vec3 diffuse = uColor * (uKeyColor * (diff1 * 0.88 + topBoost) + uAccentColor * diff2 * 0.44);
    vec3 specular = mix(uKeyColor, uColor, uMetalness * 0.5) * spec;
    vec3 emissive = uColor * uEmissive * (0.85 + 0.28 * uPulse);
    vec3 col = (ambient + diffuse + specular + emissive + uAccentColor * rim) * uExposure + vec3(uHighlight * 0.35);

    float dist = length(uEyePos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-uFogDensity * dist * dist * 0.035), 0.0, 0.78);
    col = mix(col, uFogColor, fogFactor);
    fragColor = vec4(col, uAlpha);
}
""".trimIndent()

private val STAGE_LED_FRAG_SHADER = """#version 300 es
precision highp float;
uniform float uTime;
uniform float uBrightness;
uniform float uLedOn;
uniform int uPresetId;
uniform vec3 uColA;
uniform vec3 uColB;
uniform vec3 uFogColor;
uniform vec3 uEyePos;
uniform float uFogDensity;
uniform float uAlpha;
uniform float uHighlight;
uniform float uHasText;
uniform float uTextScroll;
uniform sampler2D uTextTex;

in vec3 vNormal;
in vec3 vWorldPos;
in vec2 vUv;
out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

void main() {
    vec2 uv = clamp(vUv, 0.0, 1.0);
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uEyePos - vWorldPos);
    float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.001), 3.0);

    // Physical LED micro-diode matrix pitch
    vec2 cell = fract(uv * vec2(78.0, 44.0));
    float diodeMask = smoothstep(0.06, 0.20, cell.x) * smoothstep(0.06, 0.20, cell.y);

    vec3 col = vec3(0.0);
    if (uLedOn < 0.5) {
        // Powered OFF: realistic matte obsidian LED tile with subtle pixel grid & faint glass sheen
        float gridLine = mix(0.65, 1.0, diodeMask);
        col = vec3(0.032, 0.036, 0.048) * gridLine + vec3(0.05, 0.06, 0.09) * fresnel;
    } else {
        float t = uTime;
        vec2 cUv = uv * 2.0 - 1.0;

        if (uPresetId == 0) {
            // Aurore Pulse: smooth flowing cyan/purple gradient ribbons
            float w1 = sin(uv.x * 5.2 + t * 1.15 + sin(uv.y * 3.5 - t * 0.7)) * 0.5 + 0.5;
            float w2 = cos(uv.y * 4.4 - t * 0.9 + sin(uv.x * 6.0 + t * 0.6)) * 0.5 + 0.5;
            float ribbon = smoothstep(0.25, 0.85, sin((uv.x * 3.2 + uv.y * 2.1) - t * 1.4) * 0.5 + 0.5);
            vec3 base = mix(uColA * 0.35, uColB * 0.65, w1);
            vec3 glow = mix(uColA, vec3(0.18, 0.92, 1.0), w2);
            col = base * 0.65 + glow * (0.45 + 0.65 * ribbon);
        } else if (uPresetId == 1) {
            // Grille Néon: animated synthwave perspective grid + horizon glow
            float horizon = 0.44;
            float dy = abs(uv.y - horizon) + 0.045;
            float px = cUv.x / dy * 0.45;
            float pz = 1.0 / dy - t * 2.1;
            float gx = smoothstep(0.92, 0.99, abs(sin(px * 3.14159)));
            float gz = smoothstep(0.90, 0.99, abs(sin(pz * 3.14159)));
            float grid = max(gx, gz) * smoothstep(0.02, 0.35, abs(uv.y - horizon));
            float sunGlow = exp(-length(vec2(cUv.x * 1.3, uv.y - horizon)) * 4.2);
            col = mix(vec3(0.04, 0.03, 0.12), uColB * 0.45, sunGlow);
            col += uColA * grid * 1.35 + uColB * sunGlow * 0.95;
        } else if (uPresetId == 2) {
            // Monolithe Or: pulsing golden equalizer columns + geometric diamond lattice
            float colIdx = floor(uv.x * 24.0);
            float barH = 0.28 + 0.62 * abs(sin(t * 2.8 + colIdx * 0.72) * cos(t * 1.3 + colIdx * 0.37));
            float inBar = step(1.0 - uv.y, barH) * smoothstep(0.12, 0.22, fract(uv.x * 24.0)) * smoothstep(0.92, 0.80, fract(uv.x * 24.0));
            float diamond = smoothstep(0.92, 0.99, abs(sin((cUv.x + cUv.y) * 9.0 + t * 0.8)) * abs(cos((cUv.x - cUv.y) * 9.0 - t * 0.8)));
            vec3 goldCore = mix(uColB, uColA, 1.0 - uv.y);
            col = vec3(0.06, 0.045, 0.02) + goldCore * inBar * 1.25 + uColA * diamond * 0.9;
        } else if (uPresetId == 3) {
            // Onde Carmin: reactive spectral waveforms + center beat rings
            float waveA = sin(uv.x * 12.0 + t * 3.4) * 0.16 * (0.6 + 0.4 * sin(t * 4.5));
            float waveB = cos(uv.x * 18.0 - t * 2.7) * 0.11;
            float line1 = exp(-abs((uv.y - 0.5) - waveA) * 28.0);
            float line2 = exp(-abs((uv.y - 0.5) - waveB) * 34.0);
            float ring = smoothstep(0.86, 0.99, sin(length(cUv) * 14.0 - t * 4.2));
            col = vec3(0.05, 0.02, 0.04) + uColA * (line1 * 1.3 + ring * 0.45) + uColB * line2 * 1.1;
        } else if (uPresetId == 4) {
            // Champ d'étoiles: twinkling starfield + soft nebula wash
            vec2 sUv = uv * vec2(26.0, 14.0) + vec2(t * 0.35, 0.0);
            vec2 id = floor(sUv);
            vec2 gv = fract(sUv) - 0.5;
            float rnd = hash21(id);
            float star = smoothstep(0.32, 0.02, length(gv)) * step(0.80, rnd) * (0.4 + 0.6 * sin(t * 3.5 + rnd * 20.0));
            float neb = sin(uv.x * 3.0 + t * 0.4) * cos(uv.y * 3.0 - t * 0.3) * 0.5 + 0.5;
            col = mix(vec3(0.02, 0.03, 0.08), uColB * 0.42, neb) + mix(uColA, vec3(1.0), 0.7) * star * 1.7;
        } else if (uPresetId == 5) {
            // Égaliseur Live: 28-band colorful spectrum analyzer
            float bIdx = floor(uv.x * 28.0);
            float level = 0.22 + 0.72 * pow(max(sin(t * 3.8 + bIdx * 0.63) * 0.5 + 0.5, 0.001), 1.4);
            float barX = fract(uv.x * 28.0);
            float segY = step(0.2, fract(uv.y * 22.0));
            float lit = step(1.0 - uv.y, level) * step(0.15, barX) * step(barX, 0.85) * segY;
            vec3 grad = mix(uColA, uColB, 1.0 - uv.y);
            col = vec3(0.03, 0.04, 0.07) + grad * lit * 1.35;
        } else if (uPresetId == 6) {
            // Éclipse Solaire: blazing solar corona ring
            float r = length(cUv * vec2(1.1, 0.9));
            float corona = exp(-abs(r - 0.52) * 14.0);
            float flare = sin(atan(cUv.y, cUv.x) * 8.0 + t * 2.2) * 0.5 + 0.5;
            float core = smoothstep(0.46, 0.50, r);
            col = vec3(0.02, 0.015, 0.02) + (uColA * corona * (0.9 + 0.5 * flare) + uColB * corona * 0.6) * core;
        } else {
            // Logo Tournée / Clean Title: deep sleek architectural gradient + frame glow
            float edge = smoothstep(0.0, 0.08, uv.x) * smoothstep(1.0, 0.92, uv.x) * smoothstep(0.0, 0.08, uv.y) * smoothstep(1.0, 0.92, uv.y);
            float sweep = exp(-abs((uv.x - fract(t * 0.18)) * 4.0)) * 0.25;
            col = mix(vec3(0.04, 0.07, 0.14), uColB * 0.45, 1.0 - length(cUv) * 0.65) + uColA * ((1.0 - edge) * 0.85 + sweep);
        }

        // Overlay crisp Canvas-rendered LED custom text (scrolling/pulsing marquee)
        if (uHasText > 0.5) {
            vec2 textUv = vec2(fract(uv.x + t * uTextScroll), uv.y);
            vec4 txt = texture(uTextTex, textUv);
            float textPulse = 1.05 + 0.20 * sin(t * 3.0);
            col = mix(col, txt.rgb * textPulse, clamp(txt.a * 1.15, 0.0, 1.0));
        }

        col *= uBrightness * mix(0.84, 1.06, diodeMask);
    }

    col += vec3(uHighlight * 0.30);

    float dist = length(uEyePos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-uFogDensity * dist * dist * 0.035), 0.0, 0.72);
    col = mix(col, uFogColor, fogFactor);
    fragColor = vec4(col, uAlpha);
}
""".trimIndent()

private val LINE_VERT_SHADER = """#version 300 es
layout(location = 0) in vec3 aPos;
uniform mat4 uMVP;
void main() {
    gl_Position = uMVP * vec4(aPos, 1.0);
}
""".trimIndent()

private val LINE_FRAG_SHADER = """#version 300 es
precision mediump float;
uniform vec4 uLineColor;
out vec4 fragColor;
void main() {
    fragColor = uLineColor;
}
""".trimIndent()

class AllStage3dRenderer(
    private val context: Context,
    private val onTapSelect: (String?) -> Unit
) : GLSurfaceView.Renderer {
    internal val snapshotRef = AtomicReference(StageRenderSnapshot())

    @Volatile var yawDeg: Float = 32f
    @Volatile var pitchDeg: Float = 24f
    @Volatile var distance: Float = 27f
    @Volatile var targetY: Float = 2.2f

    private var surfaceW = 1
    private var surfaceH = 1
    private var prog = 0
    private var ledProg = 0
    private var lineProg = 0

    // Cached uniform locations for STAGE shader
    private var uMVP = -1
    private var uModel = -1
    private var uColor = -1
    private var uKeyColor = -1
    private var uAccentColor = -1
    private var uFogColor = -1
    private var uEyePos = -1
    private var uEmissive = -1
    private var uMetalness = -1
    private var uAlpha = -1
    private var uPulse = -1
    private var uHighlight = -1
    private var uFogDensity = -1
    private var uExposure = -1

    // Cached uniform locations for LED shader
    private var ledUMvp = -1
    private var ledUModel = -1
    private var ledUTime = -1
    private var ledUBrightness = -1
    private var ledULedOn = -1
    private var ledUPresetId = -1
    private var ledUColA = -1
    private var ledUColB = -1
    private var ledUFogColor = -1
    private var ledUEyePos = -1
    private var ledUFogDensity = -1
    private var ledUAlpha = -1
    private var ledUHighlight = -1
    private var ledUHasText = -1
    private var ledUTextScroll = -1
    private var ledUTextTex = -1

    // Cached uniform locations for LINE shader
    private var lMvp = -1
    private var lCol = -1

    private val viewMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)

    // GL-thread owned VBOs & dynamic Canvas text textures
    private val vboCache = HashMap<String, StageMeshSet>()
    private val textTexCache = LinkedHashMap<String, Int>(16, 0.75f, true)
    private var dummyTexId = 0
    private var gridVboId = 0
    private var gridVertCount = 0
    private var beamGpuMesh: GpuMesh? = null
    private var floorGpuMesh: GpuMesh? = null

    private var startNs = System.nanoTime()

    fun updateSnapshot(
        design: StageDesignState,
        catalog: StageCatalogBundle,
        selectedId: String?,
        graphics: GraphicsSettingsState
    ) {
        snapshotRef.set(StageRenderSnapshot(design, catalog, selectedId, graphics))
    }

    fun applyPreset(preset: StageCameraPreset) {
        yawDeg = preset.yaw
        pitchDeg = preset.pitch
        distance = preset.distance
        targetY = preset.targetY
    }

    fun pickElementAt(screenX: Float, screenY: Float) {
        val elems = snapshotRef.get().design.elements.filterNot { it.hidden }
        if (elems.isEmpty()) return
        val tmpIn = FloatArray(4)
        val tmpOut = FloatArray(4)
        var bestId: String? = null
        var bestDist = 72f

        for (el in elems) {
            tmpIn[0] = el.x
            tmpIn[1] = el.y + el.h * 0.5f
            tmpIn[2] = el.z
            tmpIn[3] = 1f
            Matrix.multiplyMV(tmpOut, 0, vpMat, 0, tmpIn, 0)
            if (tmpOut[3] <= 0.1f) continue
            val ndcX = tmpOut[0] / tmpOut[3]
            val ndcY = tmpOut[1] / tmpOut[3]
            val sx = (ndcX * 0.5f + 0.5f) * surfaceW
            val sy = (1f - (ndcY * 0.5f + 0.5f)) * surfaceH
            val d = hypot(sx - screenX, sy - screenY)
            if (d < bestDist) {
                bestDist = d
                bestId = el.id
            }
        }
        if (bestId != null) {
            onTapSelect(bestId)
        }
    }

    private fun uploadBufferToVbo(buf: FloatBuffer, floatCount: Int): Int {
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        val vbo = ids[0]
        buf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floatCount * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return vbo
    }

    private fun getStageMeshSet(shape: String, w: Float, h: Float, d: Float): StageMeshSet {
        val sw = w.coerceAtLeast(0.25f)
        val sh = h.coerceAtLeast(0.2f)
        val sd = d.coerceAtLeast(0.25f)
        val key = "${shape}_${(sw * 10).toInt()}_${(sh * 10).toInt()}_${(sd * 10).toInt()}"
        vboCache[key]?.let { return it }
        val (chassisData, displayData) = StageGeometryCache.getMeshes(shape, sw, sh, sd)
        val chassisVbo = uploadBufferToVbo(chassisData.vertexBuffer, chassisData.vertexCount * VERT_STRIDE_FLOATS)
        val chassisGpu = GpuMesh(chassisVbo, chassisData.vertexCount)
        val displayGpu = displayData?.let { dd ->
            GpuMesh(uploadBufferToVbo(dd.vertexBuffer, dd.vertexCount * VERT_STRIDE_FLOATS), dd.vertexCount)
        }
        return StageMeshSet(chassisGpu, displayGpu).also { vboCache[key] = it }
    }

    private fun createDummyTexture(): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(AndroidColor.TRANSPARENT)
        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texIds[0]
    }

    private fun getOrCreateLedTextTexture(text: String, colAHex: String, colBHex: String, isCircle: Boolean): Int {
        val clean = text.trim().take(36)
        val key = "$clean|$colAHex|$colBHex|$isCircle"
        textTexCache[key]?.let { return it }

        if (textTexCache.size >= 24) {
            val eldestKey = textTexCache.entries.firstOrNull()?.key
            if (eldestKey != null) {
                val oldTex = textTexCache.remove(eldestKey)
                if (oldTex != null && oldTex != 0) {
                    GLES30.glDeleteTextures(1, intArrayOf(oldTex), 0)
                }
            }
        }

        val texW = if (isCircle) 512 else 1024
        val texH = if (isCircle) 512 else 256
        val bmp = Bitmap.createBitmap(texW, texH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.drawColor(AndroidColor.TRANSPARENT)

        val colA = runCatching { AndroidColor.parseColor(colAHex) }.getOrDefault(0xFF38BDF8.toInt())
        val colB = runCatching { AndroidColor.parseColor(colBHex) }.getOrDefault(0xFFA855F7.toInt())

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, texW.toFloat(), 0f, colA, colB, Shader.TileMode.CLAMP)
            strokeWidth = if (isCircle) 6f else 5f
            style = Paint.Style.STROKE
        }
        if (!isCircle) {
            canvas.drawLine(40f, 38f, texW - 40f, 38f, accentPaint)
            canvas.drawLine(40f, texH - 38f, texW - 40f, texH - 38f, accentPaint)
        } else {
            canvas.drawCircle(texW / 2f, texH / 2f, texW * 0.43f, accentPaint)
        }

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = colA
            setShadowLayer(22f, 0f, 0f, colA)
        }
        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = AndroidColor.WHITE
            setShadowLayer(8f, 0f, 0f, colB)
        }

        var textSize = if (isCircle) 74f else 112f
        val maxTextWidth = texW * 0.86f
        mainPaint.textSize = textSize
        while (mainPaint.measureText(clean) > maxTextWidth && textSize > 26f) {
            textSize -= 4f
            mainPaint.textSize = textSize
        }
        glowPaint.textSize = textSize

        val fm = mainPaint.fontMetrics
        val cy = texH / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(clean, texW / 2f, cy, glowPaint)
        canvas.drawText(clean, texW / 2f, cy, mainPaint)

        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bmp.recycle()

        textTexCache[key] = texId
        return texId
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        vboCache.clear()
        textTexCache.clear()
        StageGeometryCache.clear()
        dummyTexId = createDummyTexture()

        prog = compileShaderProgram(STAGE_VERT_SHADER, STAGE_FRAG_SHADER)
        ledProg = compileShaderProgram(STAGE_VERT_SHADER, STAGE_LED_FRAG_SHADER)
        lineProg = compileShaderProgram(LINE_VERT_SHADER, LINE_FRAG_SHADER)

        if (prog != 0) {
            uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
            uModel = GLES30.glGetUniformLocation(prog, "uModel")
            uColor = GLES30.glGetUniformLocation(prog, "uColor")
            uKeyColor = GLES30.glGetUniformLocation(prog, "uKeyColor")
            uAccentColor = GLES30.glGetUniformLocation(prog, "uAccentColor")
            uFogColor = GLES30.glGetUniformLocation(prog, "uFogColor")
            uEyePos = GLES30.glGetUniformLocation(prog, "uEyePos")
            uEmissive = GLES30.glGetUniformLocation(prog, "uEmissive")
            uMetalness = GLES30.glGetUniformLocation(prog, "uMetalness")
            uAlpha = GLES30.glGetUniformLocation(prog, "uAlpha")
            uPulse = GLES30.glGetUniformLocation(prog, "uPulse")
            uHighlight = GLES30.glGetUniformLocation(prog, "uHighlight")
            uFogDensity = GLES30.glGetUniformLocation(prog, "uFogDensity")
            uExposure = GLES30.glGetUniformLocation(prog, "uExposure")
        }
        if (ledProg != 0) {
            ledUMvp = GLES30.glGetUniformLocation(ledProg, "uMVP")
            ledUModel = GLES30.glGetUniformLocation(ledProg, "uModel")
            ledUTime = GLES30.glGetUniformLocation(ledProg, "uTime")
            ledUBrightness = GLES30.glGetUniformLocation(ledProg, "uBrightness")
            ledULedOn = GLES30.glGetUniformLocation(ledProg, "uLedOn")
            ledUPresetId = GLES30.glGetUniformLocation(ledProg, "uPresetId")
            ledUColA = GLES30.glGetUniformLocation(ledProg, "uColA")
            ledUColB = GLES30.glGetUniformLocation(ledProg, "uColB")
            ledUFogColor = GLES30.glGetUniformLocation(ledProg, "uFogColor")
            ledUEyePos = GLES30.glGetUniformLocation(ledProg, "uEyePos")
            ledUFogDensity = GLES30.glGetUniformLocation(ledProg, "uFogDensity")
            ledUAlpha = GLES30.glGetUniformLocation(ledProg, "uAlpha")
            ledUHighlight = GLES30.glGetUniformLocation(ledProg, "uHighlight")
            ledUHasText = GLES30.glGetUniformLocation(ledProg, "uHasText")
            ledUTextScroll = GLES30.glGetUniformLocation(ledProg, "uTextScroll")
            ledUTextTex = GLES30.glGetUniformLocation(ledProg, "uTextTex")
        }
        if (lineProg != 0) {
            lMvp = GLES30.glGetUniformLocation(lineProg, "uMVP")
            lCol = GLES30.glGetUniformLocation(lineProg, "uLineColor")
        }

        // Floor grid lines (-22..22)
        val lines = ArrayList<Float>()
        for (i in -11..11) {
            val c = i * 2f
            lines.add(c); lines.add(0.01f); lines.add(-22f)
            lines.add(c); lines.add(0.01f); lines.add(22f)
            lines.add(-22f); lines.add(0.01f); lines.add(c)
            lines.add(22f); lines.add(0.01f); lines.add(c)
        }
        val arr = FloatArray(lines.size) { lines[it] }
        val gridBuf = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr); position(0)
        }
        gridVboId = uploadBufferToVbo(gridBuf, arr.size)
        gridVertCount = arr.size / 3

        val floorMesh = StageMeshBuilder().apply { addBox(0f, -0.09f, 0f, 54f, 0.14f, 54f) }.build()
        floorGpuMesh = GpuMesh(uploadBufferToVbo(floorMesh.vertexBuffer, floorMesh.vertexCount * VERT_STRIDE_FLOATS), floorMesh.vertexCount)

        // Volumetric spotlight cone originating from (0, 0, 0) downward to y = -12
        val beamMesh = StageMeshBuilder().apply { addCylinder(0f, -6f, 0f, 0.18f, 2.2f, 12f, 16) }.build()
        beamGpuMesh = GpuMesh(uploadBufferToVbo(beamMesh.vertexBuffer, beamMesh.vertexCount * VERT_STRIDE_FLOATS), beamMesh.vertexCount)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceW = width.coerceAtLeast(1)
        surfaceH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, surfaceW, surfaceH)
        val ratio = surfaceW.toFloat() / surfaceH.toFloat()
        Matrix.perspectiveM(projMat, 0, 46f, ratio, 0.5f, 150f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val snap = snapshotRef.get()
        val design = snap.design
        val catalog = snap.catalog
        val graphics = snap.graphics
        val curSel = snap.selectedId

        val tSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).toFloat()
        val animOn = graphics.advancedAnimations
        val pulse = if (animOn) (sin(tSec * 2.6f) * 0.5f + 0.5f) else 0.5f

        val env = catalog.showroomEnvs.firstOrNull { it.id == design.showroomEnvId }
        val light = catalog.lightingPresets.firstOrNull { it.id == design.lightingPresetId }
        val palette = catalog.palettes.firstOrNull { it.id == design.paletteId }

        val bgRgb = parseColorRgb(env?.bg ?: "#060913", 0xFF060913.toInt())
        val floorRgb = parseColorRgb(env?.floor ?: "#0A0F1C", 0xFF0A0F1C.toInt())
        val keyRgb = parseColorRgb(light?.keyColor ?: "#DBEAFE", 0xFFDBEAFE.toInt())
        val accentRgb = parseColorRgb(light?.accentColor ?: palette?.accent ?: "#38BDF8", 0xFF38BDF8.toInt())
        val secRgb = parseColorRgb(light?.secondaryColor ?: "#A855F7", 0xFFA855F7.toInt())

        val fogDensityEffective = if (graphics.depthEffects) {
            (design.lightingFogDensity * 6.2f).coerceIn(0.02f, 0.28f)
        } else {
            0.03f
        }
        val exposureEffective = design.lightingExposure.coerceIn(0.55f, 1.85f)

        GLES30.glClearColor(bgRgb[0], bgRgb[1], bgRgb[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(pitchDeg.coerceIn(2f, 89.2f).toDouble()).toFloat()
        val dist = distance.coerceIn(6f, 52f)
        val eyeX = sin(yawRad) * cos(pitchRad) * dist
        val eyeY = (sin(pitchRad) * dist + targetY).coerceAtLeast(1.0f)
        val eyeZ = cos(yawRad) * cos(pitchRad) * dist

        Matrix.setLookAtM(viewMat, 0, eyeX, eyeY, eyeZ, 0f, targetY, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        fun bindCommonStageUniforms() {
            if (prog == 0) return
            GLES30.glUseProgram(prog)
            GLES30.glUniform3f(uKeyColor, keyRgb[0], keyRgb[1], keyRgb[2])
            GLES30.glUniform3f(uAccentColor, accentRgb[0], accentRgb[1], accentRgb[2])
            GLES30.glUniform3f(uFogColor, bgRgb[0], bgRgb[1], bgRgb[2])
            GLES30.glUniform3f(uEyePos, eyeX, eyeY, eyeZ)
            GLES30.glUniform1f(uPulse, pulse)
            GLES30.glUniform1f(uFogDensity, fogDensityEffective)
            GLES30.glUniform1f(uExposure, exposureEffective)
        }

        fun drawStageMesh(
            mesh: GpuMesh,
            rgb: FloatArray,
            emissive: Float,
            metalness: Float,
            alpha: Float,
            highlight: Float
        ) {
            if (prog == 0 || mesh.vboId == 0 || mesh.vertexCount <= 0) return
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(uMVP, 1, false, mvpMat, 0)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            GLES30.glUniform3f(uColor, rgb[0], rgb[1], rgb[2])
            GLES30.glUniform1f(uEmissive, emissive)
            GLES30.glUniform1f(uMetalness, metalness)
            GLES30.glUniform1f(uAlpha, alpha)
            GLES30.glUniform1f(uHighlight, highlight)

            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mesh.vboId)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, VERT_STRIDE_BYTES, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, VERT_STRIDE_BYTES, 12)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, VERT_STRIDE_BYTES, 24)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES30.glDisableVertexAttribArray(0)
            GLES30.glDisableVertexAttribArray(1)
            GLES30.glDisableVertexAttribArray(2)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        }

        fun drawLedDisplayMesh(
            mesh: GpuMesh,
            el: StageElementInstance,
            alpha: Float,
            highlight: Float
        ) {
            if (ledProg == 0 || mesh.vboId == 0 || mesh.vertexCount <= 0) return
            GLES30.glUseProgram(ledProg)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(ledUMvp, 1, false, mvpMat, 0)
            GLES30.glUniformMatrix4fv(ledUModel, 1, false, modelMat, 0)
            GLES30.glUniform1f(ledUTime, if (animOn) tSec else 0f)

            val motionPulse = if (design.motionPlaying && el.motionEnabled && el.motionType == "pulse_light") {
                0.65f + 0.55f * (sin(tSec * (6.283f / el.motionDuration.coerceAtLeast(1f))) * 0.5f + 0.5f)
            } else 1f
            GLES30.glUniform1f(ledUBrightness, (el.ledBrightness.coerceIn(0f, 2f) * motionPulse))
            GLES30.glUniform1f(ledULedOn, if (el.lightEnabled) 1f else 0f)
            GLES30.glUniform1i(ledUPresetId, presetIdToInt(el.ledPreset))

            val cA = parseColorRgb(el.ledColorA.ifBlank { el.colorHex }, 0xFF38BDF8.toInt())
            val cB = parseColorRgb(el.ledColorB.ifBlank { "#8B5CF6" }, 0xFF8B5CF6.toInt())
            GLES30.glUniform3f(ledUColA, cA[0], cA[1], cA[2])
            GLES30.glUniform3f(ledUColB, cB[0], cB[1], cB[2])
            GLES30.glUniform3f(ledUFogColor, bgRgb[0], bgRgb[1], bgRgb[2])
            GLES30.glUniform3f(ledUEyePos, eyeX, eyeY, eyeZ)
            GLES30.glUniform1f(ledUFogDensity, fogDensityEffective)
            GLES30.glUniform1f(ledUAlpha, alpha)
            GLES30.glUniform1f(ledUHighlight, highlight)

            val effectiveText = when {
                el.ledCustomText.isNotBlank() -> el.ledCustomText
                el.ledPreset == "clean_title" -> design.name.uppercase()
                else -> ""
            }
            val hasText = el.lightEnabled && effectiveText.isNotBlank()
            GLES30.glUniform1f(ledUHasText, if (hasText) 1f else 0f)
            val isCircle = el.shape == "screen_circle"
            val scrollSpeed = if (isCircle || !animOn) 0f else 0.14f
            GLES30.glUniform1f(ledUTextScroll, scrollSpeed)

            val texId = if (hasText) {
                getOrCreateLedTextTexture(
                    effectiveText,
                    el.ledColorA.ifBlank { el.colorHex },
                    el.ledColorB.ifBlank { "#8B5CF6" },
                    isCircle
                )
            } else {
                dummyTexId
            }
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(ledUTextTex, 0)

            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mesh.vboId)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, VERT_STRIDE_BYTES, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, VERT_STRIDE_BYTES, 12)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, VERT_STRIDE_BYTES, 24)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES30.glDisableVertexAttribArray(0)
            GLES30.glDisableVertexAttribArray(1)
            GLES30.glDisableVertexAttribArray(2)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

            // Restore standard stage shader for next element
            bindCommonStageUniforms()
        }

        // 1. Arena Floor
        bindCommonStageUniforms()
        floorGpuMesh?.let {
            Matrix.setIdentityM(modelMat, 0)
            drawStageMesh(it, floorRgb, 0.0f, 0.25f, 1.0f, 0f)
        }

        // 2. Floor Grid
        if (lineProg != 0 && gridVboId != 0 && gridVertCount > 0) {
            GLES30.glUseProgram(lineProg)
            GLES30.glUniformMatrix4fv(lMvp, 1, false, vpMat, 0)
            GLES30.glUniform4f(lCol, accentRgb[0], accentRgb[1], accentRgb[2], 0.26f)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, gridVboId)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
            GLES30.glDrawArrays(GLES30.GL_LINES, 0, gridVertCount)
            GLES30.glDisableVertexAttribArray(0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        }

        // 3. Draw every visible stage element
        bindCommonStageUniforms()
        val visibleElems = design.elements.filterNot { it.hidden }
        val activeLightFixtures = ArrayList<Pair<StageElementInstance, FloatArray>>()

        for (el in visibleElems) {
            val seed = catalog.elements.firstOrNull { it.type == el.type }
            val shape = el.shape.takeIf { it.isNotBlank() && it != "box" } ?: seed?.shape ?: "box"
            val matId = el.material.ifBlank { seed?.material ?: "matte_dark" }
            val meshSet = getStageMeshSet(shape, el.w, el.h, el.d)
            val isScreen = isLedScreenElement(el)
            val isLight = isLightFixtureElement(el)

            // Compute animated transform when motionPlaying is enabled
            var dx = 0f; var dy = 0f; var dz = 0f
            var dRx = 0f; var dRy = 0f; var dRz = 0f
            if (design.motionPlaying && animOn) {
                if (shape == "moving_platform") {
                    dRy += tSec * 24f
                }
                if (el.motionEnabled) {
                    val dur = el.motionDuration.coerceAtLeast(1f)
                    val amt = el.motionAmount
                    val wave = sin(tSec * (2f * PI.toFloat() / dur))
                    when (el.motionType) {
                        "rotate_y" -> dRy += tSec * (amt / dur) * 2.2f
                        "oscillate_y" -> dy += wave * (amt * 0.04f)
                        "slide_x" -> dx += wave * (amt * 0.06f)
                        "slide_z" -> dz += wave * (amt * 0.06f)
                        "tilt_x" -> dRx += wave * (amt * 0.35f)
                    }
                }
            }

            Matrix.setIdentityM(modelMat, 0)
            val cx = el.x + dx
            val cy = el.y + el.h.coerceAtLeast(0.2f) / 2f + dy
            val cz = el.z + dz
            Matrix.translateM(modelMat, 0, cx, cy, cz)
            Matrix.rotateM(modelMat, 0, el.rotationDeg + dRy, 0f, 1f, 0f)
            if (el.rx + dRx != 0f) Matrix.rotateM(modelMat, 0, el.rx + dRx, 1f, 0f, 0f)
            if (el.rz + dRz != 0f) Matrix.rotateM(modelMat, 0, el.rz + dRz, 0f, 0f, 1f)

            val isSel = el.id == curSel
            val selHighlight = if (isSel) 0.45f + pulse * 0.35f else 0f
            val baseOpacity = el.opacity.coerceIn(0.15f, 1f)

            if (isScreen && meshSet.display != null) {
                // Screen chassis in matte dark metallic aluminum
                val chassisRgb = floatArrayOf(0.07f, 0.09f, 0.13f)
                val chassisAlpha = if (shape == "screen_transparent") (0.45f * baseOpacity) else baseOpacity
                drawStageMesh(meshSet.chassis, chassisRgb, 0.02f, 0.55f, chassisAlpha, selHighlight * 0.6f)
                // Active LED face via animated GLSL shader + Canvas text texture
                val displayAlpha = if (shape == "screen_transparent") (0.82f * baseOpacity) else baseOpacity
                drawLedDisplayMesh(meshSet.display, el, displayAlpha, selHighlight)
            } else {
                val rgb = if (isLight && !el.lightEnabled) {
                    floatArrayOf(0.10f, 0.12f, 0.16f)
                } else {
                    parseColorRgb(el.colorHex, 0xFF38BDF8.toInt())
                }
                val (emissive, metal, matAlpha) = when (matId) {
                    "neon_emissive" -> Triple(if (isLight && !el.lightEnabled) 0.02f else 1.05f, 0.15f, 1.0f)
                    "led_panel" -> Triple(if (!el.lightEnabled) 0.02f else 0.72f, 0.22f, 1.0f)
                    "chrome_mirror" -> Triple(0.06f, 0.96f, 1.0f)
                    "gold_luxe" -> Triple(0.10f, 0.90f, 1.0f)
                    "metal_brushed" -> Triple(0.04f, 0.84f, 1.0f)
                    "glass_acrylic" -> Triple(0.20f, 0.30f, 0.62f)
                    else -> Triple(0.02f, 0.16f, 1.0f)
                }
                drawStageMesh(meshSet.chassis, rgb, emissive, metal, matAlpha * baseOpacity, selHighlight)

                if (isLight && el.lightEnabled && el.shape !in setOf("light_bar", "trim_bar")) {
                    activeLightFixtures += el to floatArrayOf(cx, cy, cz)
                }
            }
        }

        // 4. Volumetric additive animated spotlight beams (real fixtures + showroom ambiance)
        if (graphics.depthEffects && graphics.mode != "performance") {
            beamGpuMesh?.let { bm ->
                GLES30.glDepthMask(false)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
                bindCommonStageUniforms()

                val beamMode = design.beamMode
                val fixtures = activeLightFixtures

                if (fixtures.isNotEmpty()) {
                    fixtures.forEachIndexed { idx, (el, pos) ->
                        val col = parseColorRgb(el.colorHex, 0xFF38BDF8.toInt())
                        val rangeScale = (el.lightRange / 12f).coerceIn(0.45f, 1.9f)
                        val widthScale = (tan(Math.toRadians((el.lightAngle * 0.5f).coerceIn(10f, 55f).toDouble())).toFloat() / 0.25f)
                            .coerceIn(0.55f, 2.2f)

                        var tiltZ = 0f
                        var tiltX = 12f
                        var intensityMult = 1f

                        when (beamMode) {
                            "static" -> {
                                tiltZ = (el.x * -1.4f).coerceIn(-25f, 25f)
                                tiltX = if (el.z < 0f) 16f else -12f
                            }
                            "slow_sweep" -> {
                                val phase = idx * 1.45f
                                tiltZ = if (animOn) sin(tSec * 0.95f + phase) * 24f else 0f
                                tiltX = (if (el.z < 0f) 18f else -12f) + if (animOn) cos(tSec * 0.72f + phase) * 12f else 0f
                            }
                            "strobe" -> {
                                val strobeWave = if (animOn) ((sin(tSec * 18f + idx * 1.1f) > 0.2f).let { if (it) 1.55f else 0.12f }) else 1f
                                intensityMult = strobeWave
                                tiltZ = if (animOn) sin(tSec * 3.1f + idx) * 18f else 0f
                                tiltX = 14f
                            }
                            "synced" -> {
                                val syncZ = if (animOn) sin(tSec * 1.65f) * 26f else 0f
                                val syncX = if (animOn) cos(tSec * 1.65f) * 14f else 0f
                                val beat = if (animOn) (0.72f + 0.55f * (sin(tSec * 6.7f) * 0.5f + 0.5f).pow(2f)) else 1f
                                tiltZ = if (el.x < 0f) syncZ else -syncZ
                                tiltX = 14f + syncX
                                intensityMult = beat
                            }
                        }

                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, pos[0], pos[1] - 0.2f, pos[2])
                        Matrix.rotateM(modelMat, 0, el.rotationDeg, 0f, 1f, 0f)
                        Matrix.rotateM(modelMat, 0, tiltZ, 0f, 0f, 1f)
                        Matrix.rotateM(modelMat, 0, tiltX, 1f, 0f, 0f)
                        if (el.shape == "fx_beam" || el.shape == "volumetric") {
                            // Upward/fan beam from stage floor FX emitters
                            Matrix.rotateM(modelMat, 0, 180f, 1f, 0f, 0f)
                        }
                        Matrix.scaleM(modelMat, 0, widthScale, rangeScale, widthScale)

                        val alpha = (0.09f * el.lightIntensity * intensityMult).coerceIn(0.02f, 0.34f)
                        drawStageMesh(bm, col, 1.1f * intensityMult, 0.0f, alpha, 0f)
                    }
                } else {
                    // Ambient showroom roof beams if no spotlight fixtures are on stage yet
                    val beamCount = if (graphics.mode == "advanced") 4 else 2
                    for (i in 0 until beamCount) {
                        val side = if (i % 2 == 0) -1f else 1f
                        val bx = side * (6f + (i / 2) * 3.5f)
                        val sway = when {
                            !animOn || beamMode == "static" -> 0f
                            beamMode == "synced" -> sin(tSec * 1.65f) * 20f * side
                            else -> sin(tSec * 1.15f + i * 1.7f) * 16f
                        }
                        val strobeA = if (beamMode == "strobe" && animOn) {
                            if (sin(tSec * 17f + i) > 0.25f) 0.22f else 0.02f
                        } else 0.12f
                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, bx, 10.5f, -3.5f)
                        Matrix.rotateM(modelMat, 0, side * 18f + sway, 0f, 0f, 1f)
                        Matrix.rotateM(modelMat, 0, 14f, 1f, 0f, 0f)
                        val col = if (i % 2 == 0) accentRgb else secRgb
                        drawStageMesh(bm, col, 0.9f, 0.0f, strobeA, 0f)
                    }
                }

                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                GLES30.glDepthMask(true)
            }
        }
    }
}

private class InteractiveStageGLSurfaceView(
    context: Context,
    val renderer: AllStage3dRenderer
) : GLSurfaceView(context) {
    private var prevX = 0f
    private var prevY = 0f
    private var downX = 0f
    private var downY = 0f
    private var moved = false

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            renderer.distance = (renderer.distance / detector.scaleFactor).coerceIn(6f, 52f)
            requestRender()
            return true
        }
    })

    init {
        setEGLContextClientVersion(3)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                prevX = event.x; prevY = event.y
                downX = event.x; downY = event.y
                moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - prevX
                    val dy = event.y - prevY
                    renderer.yawDeg -= dx * 0.42f
                    renderer.pitchDeg = (renderer.pitchDeg + dy * 0.32f).coerceIn(2f, 89.2f)
                    prevX = event.x; prevY = event.y
                    if (hypot(event.x - downX, event.y - downY) > 12f) moved = true
                    requestRender()
                }
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!moved) {
                    val tx = event.x; val ty = event.y
                    queueEvent { renderer.pickElementAt(tx, ty) }
                }
            }
            MotionEvent.ACTION_CANCEL -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }
}

@Composable
fun AllStage3dViewport(
    design: StageDesignState,
    catalog: StageCatalogBundle,
    selectedId: String?,
    cameraPreset: StageCameraPreset,
    presetTrigger: Int,
    graphics: GraphicsSettingsState,
    onSelectElement: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val rendererHolder = remember { arrayOfNulls<AllStage3dRenderer>(1) }
    val glViewHolder = remember { arrayOfNulls<InteractiveStageGLSurfaceView>(1) }

    LaunchedEffect(cameraPreset, presetTrigger) {
        rendererHolder[0]?.applyPreset(cameraPreset)
        glViewHolder[0]?.requestRender()
    }

    LaunchedEffect(design, catalog, selectedId, graphics) {
        rendererHolder[0]?.updateSnapshot(design, catalog, selectedId, graphics)
        glViewHolder[0]?.requestRender()
    }

    AndroidView(
        factory = { ctx ->
            val r = AllStage3dRenderer(ctx) { hitId ->
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onSelectElement(hitId)
                }
            }
            r.updateSnapshot(design, catalog, selectedId, graphics)
            r.applyPreset(cameraPreset)
            rendererHolder[0] = r
            InteractiveStageGLSurfaceView(ctx, r).also { glViewHolder[0] = it }
        },
        update = { view ->
            view.renderer.updateSnapshot(design, catalog, selectedId, graphics)
            view.requestRender()
        },
        modifier = modifier.fillMaxSize()
    )
}

/**
 * 100% Native Jetpack Compose Canvas 3D Isometric Miniature Preview for AllStage "Projets récents".
 * Projects each visible StageElementInstance in true isometric 3D space above a perspective grid.
 */
@Composable
fun StageDesign3dThumbnail(
    design: StageDesignState,
    paletteAccentHex: String,
    modifier: Modifier = Modifier
) {
    val accentCol = remember(paletteAccentHex) {
        val c = runCatching { AndroidColor.parseColor(paletteAccentHex) }.getOrDefault(0xFF38BDF8.toInt())
        Color(c)
    }

    Canvas(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF0A1022), Color(0xFF050812)))
        )
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.68f
        val scale = minOf(w, h) * 0.042f

        fun isoProject(px: Float, py: Float, pz: Float): Offset {
            val sx = cx + (px - pz) * 0.86f * scale
            val sy = cy + (px + pz) * 0.42f * scale - py * scale
            return Offset(sx, sy)
        }

        for (i in -3..3) {
            val g = i * 3.5f
            drawLine(accentCol.copy(alpha = 0.18f), isoProject(g, 0f, -10.5f), isoProject(g, 0f, 10.5f), strokeWidth = 1f)
            drawLine(accentCol.copy(alpha = 0.18f), isoProject(-10.5f, 0f, g), isoProject(10.5f, 0f, g), strokeWidth = 1f)
        }

        val sorted = design.elements.filterNot { it.hidden }.sortedBy { it.x + it.z + it.y * 0.1f }
        for (el in sorted) {
            val baseCol = Color(runCatching { AndroidColor.parseColor(el.colorHex) }.getOrDefault(0xFF38BDF8.toInt()))
            val hw = el.w.coerceIn(0.6f, 18f) * 0.45f
            val hd = el.d.coerceIn(0.6f, 14f) * 0.45f
            val eh = el.h.coerceIn(0.35f, 9f)
            val y0 = el.y
            val y1 = el.y + eh

            val rad = Math.toRadians(el.rotationDeg.toDouble())
            val cR = cos(rad).toFloat()
            val sR = sin(rad).toFloat()
            fun corner(lx: Float, ly: Float, lz: Float): Offset {
                val rx = lx * cR - lz * sR
                val rz = lx * sR + lz * cR
                return isoProject(el.x + rx, ly, el.z + rz)
            }

            val t0 = corner(-hw, y1, -hd)
            val t1 = corner(hw, y1, -hd)
            val t2 = corner(hw, y1, hd)
            val t3 = corner(-hw, y1, hd)
            val b1 = corner(hw, y0, -hd)
            val b2 = corner(hw, y0, hd)
            val b3 = corner(-hw, y0, hd)

            val rightFace = Path().apply { moveTo(t1.x, t1.y); lineTo(t2.x, t2.y); lineTo(b2.x, b2.y); lineTo(b1.x, b1.y); close() }
            val frontFace = Path().apply { moveTo(t3.x, t3.y); lineTo(t2.x, t2.y); lineTo(b2.x, b2.y); lineTo(b3.x, b3.y); close() }
            val topFace = Path().apply { moveTo(t0.x, t0.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close() }

            drawPath(rightFace, baseCol.copy(alpha = 0.65f))
            drawPath(frontFace, baseCol.copy(alpha = 0.82f))
            drawPath(topFace, baseCol.copy(alpha = 0.96f))
            drawPath(topFace, Color.White.copy(alpha = 0.28f), style = Stroke(width = 1f))
        }
    }
}
