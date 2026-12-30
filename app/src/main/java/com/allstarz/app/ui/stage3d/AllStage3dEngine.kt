package com.allstarz.app.ui.stage3d

import android.content.Context
import android.graphics.Color as AndroidColor
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.allstarz.app.core.data.StageCatalogBundle
import com.allstarz.app.core.model.GraphicsSettingsState
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.model.StageElementInstance
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * 100% Native OpenGL ES 3.0 3D Engine for ALL STAGE.
 * - Real-time procedural 3D geometry for ALL 54 catalog elements
 * - Dynamic directional + ambient + rim/neon emissive lighting & fog
 * - Volumetric additive spotlight beams & animated LED pulsing
 * - Full tactile orbital camera (drag 360°, pinch zoom, tap to select)
 * - 6 preset camera views: Pano, Face, Arrière, Côté, Dessus, Immersif
 */
enum class StageCameraPreset(val label: String, val yaw: Float, val pitch: Float, val distance: Float, val targetY: Float) {
    PANO("Pano", 32f, 22f, 28f, 2.2f),
    FACE("Face", 0f, 12f, 24f, 2.5f),
    BACK("Arrière", 180f, 18f, 24f, 2.6f),
    SIDE("Côté", 90f, 15f, 23f, 2.3f),
    TOP("Dessus", 0f, 82f, 30f, 0.5f),
    IMMERSIVE("Immersif", 14f, 6f, 11f, 2.2f)
}

internal data class MeshData(
    val vertexBuffer: FloatBuffer, // interleaved: x, y, z, nx, ny, nz
    val vertexCount: Int
)

internal class StageMeshBuilder {
    private val data = ArrayList<Float>(1024)

    private fun pushVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
    }

    private fun pushTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        pushVert(ax, ay, az, nx, ny, nz)
        pushVert(bx, by, bz, nx, ny, nz)
        pushVert(cx, cy, cz, nx, ny, nz)
    }

    private fun pushQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float
    ) {
        pushTri(ax, ay, az, bx, by, bz, cx, cy, cz)
        pushTri(ax, ay, az, cx, cy, cz, dx, dy, dz)
    }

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
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = cx + c0 * rBot; val bz0 = cz + s0 * rBot
            val bx1 = cx + c1 * rBot; val bz1 = cz + s1 * rBot
            val tx0 = cx + c0 * rTop; val tz0 = cz + s0 * rTop
            val tx1 = cx + c1 * rTop; val tz1 = cz + s1 * rTop
            pushQuad(bx0, y0, bz0, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz0)
            if (rTop > 0.01f) pushTri(cx, y1, cz, tx1, y1, tz1, tx0, y1, tz0)
            if (rBot > 0.01f) pushTri(cx, y0, cz, bx0, y0, bz0, bx1, y0, bz1)
        }
    }

    fun addRing(cx: Float, cy: Float, cz: Float, outerR: Float, innerR: Float, h: Float, segs: Int = 22) {
        val y0 = cy - h / 2f
        val y1 = cy + h / 2f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val ox0 = cx + c0 * outerR; val oz0 = cz + s0 * outerR
            val ox1 = cx + c1 * outerR; val oz1 = cz + s1 * outerR
            val ix0 = cx + c0 * innerR; val iz0 = cz + s0 * innerR
            val ix1 = cx + c1 * innerR; val iz1 = cz + s1 * innerR
            // Outer
            pushQuad(ox0, y0, oz0, ox1, y0, oz1, ox1, y1, oz1, ox0, y1, oz0)
            // Inner
            pushQuad(ix1, y0, iz1, ix0, y0, iz0, ix0, y1, iz0, ix1, y1, iz1)
            // Top
            pushQuad(ix0, y1, iz0, ox0, y1, oz0, ox1, y1, oz1, ix1, y1, iz1)
            // Bottom
            pushQuad(ox0, y0, oz0, ix0, y0, iz0, ix1, y0, iz1, ox1, y0, oz1)
        }
    }

    fun addVerticalRing(cx: Float, cy: Float, cz: Float, radius: Float, tubeR: Float, depth: Float, segs: Int = 22) {
        val rOut = radius
        val rIn = (radius - tubeR).coerceAtLeast(0.1f)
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

    fun addArch(cx: Float, cy: Float, cz: Float, width: Float, height: Float, depth: Float, thick: Float = 0.65f) {
        val halfSpan = width / 2f
        val legH = height * 0.55f
        val archR = halfSpan - thick / 2f
        val segs = 14
        // Left & right legs
        addBox(cx - halfSpan + thick / 2f, cy - height / 2f + legH / 2f, cz, thick, legH, depth)
        addBox(cx + halfSpan - thick / 2f, cy - height / 2f + legH / 2f, cz, thick, legH, depth)
        // Curved top segments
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

    fun addCurvedScreen(w: Float, h: Float, d: Float, segs: Int = 14) {
        val arc = w * 0.68f
        val halfH = h / 2f
        val curveDepth = d.coerceAtLeast(0.9f)
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs - 0.5f
            val t1 = (i + 1).toFloat() / segs - 0.5f
            val x0 = t0 * w; val z0 = (1f - 4f * t0 * t0) * curveDepth * -0.65f + curveDepth * 0.2f
            val x1 = t1 * w; val z1 = (1f - 4f * t1 * t1) * curveDepth * -0.65f + curveDepth * 0.2f
            val th = 0.24f
            // Front
            pushQuad(x0, -halfH, z0, x1, -halfH, z1, x1, halfH, z1, x0, halfH, z0)
            // Back
            pushQuad(x1, -halfH, z1 - th, x0, -halfH, z0 - th, x0, halfH, z0 - th, x1, halfH, z1 - th)
            // Top
            pushQuad(x0, halfH, z0, x1, halfH, z1, x1, halfH, z1 - th, x0, halfH, z0 - th)
        }
        // Subtle support feet
        addBox(-arc * 0.55f, -halfH - 0.15f, -0.1f, 0.35f, 0.3f, 0.5f)
        addBox(arc * 0.55f, -halfH - 0.15f, -0.1f, 0.35f, 0.3f, 0.5f)
    }

    fun addRamp(w: Float, h: Float, d: Float) {
        val hw = w / 2f; val hh = h / 2f; val hd = d / 2f
        // Slope from front bottom (-hh, +hd) to back top (+hh, -hd)
        pushQuad(-hw, -hh, hd, hw, -hh, hd, hw, hh, -hd, -hw, hh, -hd)
        // Back
        pushQuad(hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd)
        // Left & right triangles
        pushTri(-hw, -hh, hd, -hw, hh, -hd, -hw, -hh, -hd)
        pushTri(hw, -hh, hd, hw, -hh, -hd, hw, hh, -hd)
        // Bottom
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
        // Left & right towers
        addBox(-w / 2f + col / 2f, 0f, 0f, col, h, col)
        addBox(w / 2f - col / 2f, 0f, 0f, col, h, col)
        // Top double-rail beam
        addBox(0f, h / 2f - col * 0.4f, 0f, w, col * 0.75f, col)
        addBox(0f, h / 2f - col * 1.35f, 0f, w - col * 1.4f, col * 0.28f, col * 0.65f)
        // Cross struts along top span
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
        return MeshData(buf, arr.size / 6)
    }
}

/**
 * Maps every one of the 54 catalog shapes to a faithful procedural 3D mesh.
 */
internal object StageGeometryCache {
    private val cache = HashMap<String, MeshData>()

    fun clear() = cache.clear()

    fun getMesh(shape: String, w: Float, h: Float, d: Float): MeshData {
        val key = "${shape}_${(w * 10).toInt()}_${(h * 10).toInt()}_${(d * 10).toInt()}"
        cache[key]?.let { return it }

        val b = StageMeshBuilder()
        when (shape) {
            "runway_t" -> {
                b.addBox(0f, 0f, -d * 0.1f, w * 0.30f, h, d * 0.85f)
                b.addBox(0f, 0f, d * 0.34f, w, h, d * 0.28f)
            }
            "runway_cross" -> {
                b.addBox(0f, 0f, 0f, w * 0.28f, h, d)
                b.addBox(0f, 0f, d * 0.08f, w, h, d * 0.28f)
            }
            "cylinder" -> b.addCylinder(0f, 0f, 0f, minOf(w, d) / 2f, minOf(w, d) / 2f, h, 22)
            "polygon" -> b.addCylinder(0f, 0f, 0f, minOf(w, d) / 2f, minOf(w, d) / 2f, h, 8)
            "multilevel" -> {
                b.addBox(0f, -h * 0.26f, 0f, w, h * 0.48f, d)
                b.addBox(0f, h * 0.12f, -d * 0.14f, w * 0.72f, h * 0.34f, d * 0.62f)
                b.addBox(0f, h * 0.38f, -d * 0.22f, w * 0.40f, h * 0.24f, d * 0.38f)
            }
            "ring_stage" -> {
                val r = minOf(w, d) / 2f
                b.addRing(0f, 0f, 0f, r, r * 0.56f, h, 26)
                b.addCylinder(0f, 0f, 0f, r * 0.32f, r * 0.36f, h * 1.15f, 20)
            }
            "moving_platform" -> {
                b.addCylinder(0f, -h * 0.15f, 0f, minOf(w, d) * 0.48f, minOf(w, d) * 0.52f, h * 0.6f, 20)
                b.addCylinder(0f, h * 0.22f, 0f, minOf(w, d) * 0.42f, minOf(w, d) * 0.42f, h * 0.4f, 20)
            }
            "stairs" -> b.addStairs(w, h, d, 5)
            "stairs_curved" -> b.addCurvedStairs(w, h, d, 7)
            "ramp" -> b.addRamp(w, h, d)
            "truss" -> b.addTrussFrame(w, h, d)
            "rig" -> {
                b.addBox(0f, 0f, -d / 2f + 0.25f, w, h, 0.45f)
                b.addBox(0f, 0f, d / 2f - 0.25f, w, h, 0.45f)
                for (i in -2..2) {
                    b.addBox(i * (w / 5f), 0f, 0f, 0.3f, h * 0.7f, d)
                }
            }
            "tower", "light_tower" -> b.addTower(w, h, d)
            "monumental_frame" -> {
                b.addTower(1.8f, h, d).also {}
                // Reposition cleanly via explicit monumental columns & beams
                val mb = StageMeshBuilder()
                mb.addBox(-w * 0.44f, 0f, 0f, 2.0f, h, d)
                mb.addBox(w * 0.44f, 0f, 0f, 2.0f, h, d)
                mb.addBox(0f, h * 0.44f, 0f, w, 1.8f, d * 0.85f)
                mb.addArch(0f, 0.2f, 0f, w * 0.82f, h * 0.88f, d * 0.6f, 0.9f)
                return mb.build().also { cache[key] = it }
            }
            "screen", "screen_transparent", "panel_custom", "backdrop", "drape" -> b.addBox(0f, 0f, 0f, w, h, d.coerceAtLeast(0.28f))
            "screen_curved" -> b.addCurvedScreen(w, h, d)
            "screen_circle" -> b.addVerticalRing(0f, 0f, 0f, minOf(w, h) / 2f, minOf(w, h) * 0.42f, d.coerceAtLeast(0.35f), 24)
            "screen_ring" -> b.addRing(0f, 0f, 0f, minOf(w, d) / 2f, minOf(w, d) / 2f - 0.55f, h, 26)
            "screen_floor" -> b.addBox(0f, 0f, 0f, w, h.coerceAtLeast(0.2f), d)
            "screen_monumental" -> {
                b.addCurvedScreen(w, h, d.coerceAtLeast(1.8f), 16)
                b.addBox(-w * 0.48f, 0f, -0.3f, 1.1f, h * 1.04f, 0.9f)
                b.addBox(w * 0.48f, 0f, -0.3f, 1.1f, h * 1.04f, 0.9f)
            }
            "spotlight", "followspot" -> {
                b.addBox(0f, -h * 0.35f, 0f, w * 0.7f, h * 0.28f, d * 0.7f)
                b.addCylinder(0f, h * 0.1f, 0f, w * 0.26f, w * 0.36f, h * 0.7f, 12)
            }
            "light_bar", "trim_bar" -> b.addBox(0f, 0f, 0f, w, h.coerceAtLeast(0.25f), d.coerceAtLeast(0.25f))
            "fx_beam", "volumetric" -> b.addCylinder(0f, h * 0.5f, 0f, w * 0.18f, w * 0.45f, h.coerceAtLeast(0.8f), 12)
            "fog" -> {
                b.addBox(0f, -h * 0.15f, 0f, w, h * 0.7f, d)
                b.addCylinder(0f, h * 0.32f, 0f, w * 0.22f, w * 0.3f, h * 0.28f, 10)
            }
            "arch" -> b.addArch(0f, 0f, 0f, w, h, d, 0.72f)
            "speaker" -> {
                for (i in -2..2) {
                    b.addBox(0f, i * (h / 5.2f), (2 - abs(i)) * 0.08f, w, h / 5.6f, d * 0.88f)
                }
            }
            "monolith" -> {
                b.addCylinder(0f, 0f, 0f, w * 0.36f, w * 0.56f, h, 4)
            }
            "geo_cube" -> b.addBox(0f, 0f, 0f, w, h, d)
            "prism" -> b.addCylinder(0f, 0f, 0f, 0.05f, minOf(w, d) * 0.55f, h, 6)
            "sculpture_ring" -> b.addVerticalRing(0f, 0f, 0f, minOf(w, h) / 2f, 0.55f, d.coerceAtLeast(0.55f), 26)
            "sculpture_knot" -> {
                b.addVerticalRing(0f, 0f, 0f, minOf(w, h) * 0.36f, 0.42f, 0.45f, 20)
                b.addRing(0f, 0f, 0f, minOf(w, d) * 0.55f, minOf(w, d) * 0.34f, 0.45f, 20)
            }
            else -> b.addBox(0f, 0f, 0f, w, h, d)
        }
        return b.build().also { cache[key] = it }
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

internal fun compileShaderProgram(vertexSrc: String, fragmentSrc: String): Int {
    fun compile(type: Int, src: String): Int {
        val sh = GLES30.glCreateShader(type)
        GLES30.glShaderSource(sh, src)
        GLES30.glCompileShader(sh)
        return sh
    }
    val vs = compile(GLES30.GL_VERTEX_SHADER, vertexSrc)
    val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
    val prog = GLES30.glCreateProgram()
    GLES30.glAttachShader(prog, vs)
    GLES30.glAttachShader(prog, fs)
    GLES30.glLinkProgram(prog)
    return prog
}

private val STAGE_VERT_SHADER = """#version 300 es
uniform mat4 uMVP;
uniform mat4 uModel;
in vec3 aPos;
in vec3 aNormal;
out vec3 vNormal;
out vec3 vWorldPos;
void main() {
    vec4 world = uModel * vec4(aPos, 1.0);
    vWorldPos = world.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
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
in vec3 vNormal;
in vec3 vWorldPos;
out vec4 fragColor;
void main() {
    vec3 N = normalize(vNormal);
    vec3 L1 = normalize(vec3(0.45, 0.85, 0.65));
    vec3 L2 = normalize(vec3(-0.6, 0.5, -0.4));
    vec3 V = normalize(uEyePos - vWorldPos);
    vec3 H1 = normalize(L1 + V);

    float diff1 = max(dot(N, L1), 0.0);
    float diff2 = max(dot(N, L2), 0.0);
    float shininess = mix(14.0, 64.0, uMetalness);
    float spec = pow(max(dot(N, H1), 0.0), shininess) * mix(0.18, 0.95, uMetalness);
    float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.35;

    vec3 ambient = uColor * 0.28;
    vec3 diffuse = uColor * (uKeyColor * diff1 * 0.85 + uAccentColor * diff2 * 0.42);
    vec3 specular = mix(uKeyColor, uColor, uMetalness * 0.5) * spec;
    vec3 emissive = uColor * uEmissive * (0.85 + 0.28 * uPulse);
    vec3 col = ambient + diffuse + specular + emissive + uAccentColor * rim + vec3(uHighlight * 0.35);

    float dist = length(uEyePos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-uFogDensity * dist * dist * 0.06), 0.0, 0.88);
    col = mix(col, uFogColor, fogFactor);
    fragColor = vec4(col, uAlpha);
}
""".trimIndent()

private val LINE_VERT_SHADER = """#version 300 es
uniform mat4 uMVP;
in vec3 aPos;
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
    @Volatile var design: StageDesignState = StageDesignState()
    @Volatile var catalog: StageCatalogBundle = StageCatalogBundle()
    @Volatile var selectedId: String? = null
    @Volatile var graphics: GraphicsSettingsState = GraphicsSettingsState()

    @Volatile var yawDeg: Float = 32f
    @Volatile var pitchDeg: Float = 22f
    @Volatile var distance: Float = 28f
    @Volatile var targetY: Float = 2.2f

    private var surfaceW = 1
    private var surfaceH = 1
    private var prog = 0
    private var lineProg = 0

    private val viewMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)

    private var gridBuf: FloatBuffer? = null
    private var gridVertCount = 0
    private var beamMesh: MeshData? = null
    private var floorMesh: MeshData? = null

    private var startNs = System.nanoTime()

    fun applyPreset(preset: StageCameraPreset) {
        yawDeg = preset.yaw
        pitchDeg = preset.pitch
        distance = preset.distance
        targetY = preset.targetY
    }

    fun pickElementAt(screenX: Float, screenY: Float) {
        val elems = design.elements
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

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        StageGeometryCache.clear()
        prog = compileShaderProgram(STAGE_VERT_SHADER, STAGE_FRAG_SHADER)
        lineProg = compileShaderProgram(LINE_VERT_SHADER, LINE_FRAG_SHADER)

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
        gridBuf = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr); position(0)
        }
        gridVertCount = arr.size / 3

        val fb = StageMeshBuilder().apply { addBox(0f, -0.08f, 0f, 52f, 0.14f, 52f) }
        floorMesh = fb.build()

        val bm = StageMeshBuilder().apply { addCylinder(0f, 0f, 0f, 0.25f, 3.2f, 14f, 14) }
        beamMesh = bm.build()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceW = width.coerceAtLeast(1)
        surfaceH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, surfaceW, surfaceH)
        val ratio = surfaceW.toFloat() / surfaceH.toFloat()
        Matrix.perspectiveM(projMat, 0, 46f, ratio, 0.5f, 120f)
    }

    override fun onDrawFrame(gl: GL10?) {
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

        GLES30.glClearColor(bgRgb[0], bgRgb[1], bgRgb[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(pitchDeg.coerceIn(4f, 86f).toDouble()).toFloat()
        val dist = distance.coerceIn(7f, 48f)
        val eyeX = sin(yawRad) * cos(pitchRad) * dist
        val eyeY = (sin(pitchRad) * dist + targetY).coerceAtLeast(1.1f)
        val eyeZ = cos(yawRad) * cos(pitchRad) * dist

        Matrix.setLookAtM(viewMat, 0, eyeX, eyeY, eyeZ, 0f, targetY, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        GLES30.glUseProgram(prog)
        val aPos = GLES30.glGetAttribLocation(prog, "aPos")
        val aNorm = GLES30.glGetAttribLocation(prog, "aNormal")
        val uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
        val uModel = GLES30.glGetUniformLocation(prog, "uModel")
        val uColor = GLES30.glGetUniformLocation(prog, "uColor")
        val uKeyColor = GLES30.glGetUniformLocation(prog, "uKeyColor")
        val uAccentColor = GLES30.glGetUniformLocation(prog, "uAccentColor")
        val uFogColor = GLES30.glGetUniformLocation(prog, "uFogColor")
        val uEyePos = GLES30.glGetUniformLocation(prog, "uEyePos")
        val uEmissive = GLES30.glGetUniformLocation(prog, "uEmissive")
        val uMetalness = GLES30.glGetUniformLocation(prog, "uMetalness")
        val uAlpha = GLES30.glGetUniformLocation(prog, "uAlpha")
        val uPulse = GLES30.glGetUniformLocation(prog, "uPulse")
        val uHighlight = GLES30.glGetUniformLocation(prog, "uHighlight")
        val uFogDensity = GLES30.glGetUniformLocation(prog, "uFogDensity")

        GLES30.glUniform3f(uKeyColor, keyRgb[0], keyRgb[1], keyRgb[2])
        GLES30.glUniform3f(uAccentColor, accentRgb[0], accentRgb[1], accentRgb[2])
        GLES30.glUniform3f(uFogColor, bgRgb[0], bgRgb[1], bgRgb[2])
        GLES30.glUniform3f(uEyePos, eyeX, eyeY, eyeZ)
        GLES30.glUniform1f(uPulse, pulse)
        GLES30.glUniform1f(uFogDensity, if (graphics.depthEffects) 0.16f else 0.04f)

        GLES30.glEnableVertexAttribArray(aPos)
        GLES30.glEnableVertexAttribArray(aNorm)

        fun drawMesh(
            mesh: MeshData,
            rgb: FloatArray,
            emissive: Float,
            metalness: Float,
            alpha: Float,
            highlight: Float
        ) {
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(uMVP, 1, false, mvpMat, 0)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            GLES30.glUniform3f(uColor, rgb[0], rgb[1], rgb[2])
            GLES30.glUniform1f(uEmissive, emissive)
            GLES30.glUniform1f(uMetalness, metalness)
            GLES30.glUniform1f(uAlpha, alpha)
            GLES30.glUniform1f(uHighlight, highlight)

            mesh.vertexBuffer.position(0)
            GLES30.glVertexAttribPointer(aPos, 3, GLES30.GL_FLOAT, false, 24, mesh.vertexBuffer)
            mesh.vertexBuffer.position(3)
            GLES30.glVertexAttribPointer(aNorm, 3, GLES30.GL_FLOAT, false, 24, mesh.vertexBuffer)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
        }

        // 1. Arena Floor
        floorMesh?.let {
            Matrix.setIdentityM(modelMat, 0)
            drawMesh(it, floorRgb, 0.0f, 0.25f, 1.0f, 0f)
        }

        // 2. Floor Grid
        gridBuf?.let { gb ->
            GLES30.glUseProgram(lineProg)
            val lPos = GLES30.glGetAttribLocation(lineProg, "aPos")
            val lMvp = GLES30.glGetUniformLocation(lineProg, "uMVP")
            val lCol = GLES30.glGetUniformLocation(lineProg, "uLineColor")
            GLES30.glUniformMatrix4fv(lMvp, 1, false, vpMat, 0)
            GLES30.glUniform4f(lCol, accentRgb[0], accentRgb[1], accentRgb[2], 0.22f)
            gb.position(0)
            GLES30.glEnableVertexAttribArray(lPos)
            GLES30.glVertexAttribPointer(lPos, 3, GLES30.GL_FLOAT, false, 12, gb)
            GLES30.glDrawArrays(GLES30.GL_LINES, 0, gridVertCount)
            GLES30.glDisableVertexAttribArray(lPos)
            GLES30.glUseProgram(prog)
        }

        // 3. Draw every stage element procedurally
        val curSel = selectedId
        val elems = design.elements
        for (el in elems) {
            val seed = catalog.elements.firstOrNull { it.type == el.type }
            val shape = el.shape.takeIf { it.isNotBlank() && it != "box" } ?: seed?.shape ?: "box"
            val matId = el.material.ifBlank { seed?.material ?: "matte_dark" }
            val mesh = StageGeometryCache.getMesh(shape, el.w, el.h, el.d)
            val rgb = parseColorRgb(el.colorHex, 0xFF38BDF8.toInt())

            val (emissive, metal, alpha) = when (matId) {
                "neon_emissive" -> Triple(1.05f, 0.15f, 1.0f)
                "led_panel" -> Triple(0.68f, 0.22f, 1.0f)
                "chrome_mirror" -> Triple(0.05f, 0.96f, 1.0f)
                "gold_luxe" -> Triple(0.08f, 0.90f, 1.0f)
                "metal_brushed" -> Triple(0.02f, 0.84f, 1.0f)
                "glass_acrylic" -> Triple(0.18f, 0.30f, 0.56f)
                else -> Triple(0.0f, 0.12f, 1.0f)
            }

            Matrix.setIdentityM(modelMat, 0)
            val rotY = el.rotationDeg + if (shape == "moving_platform" && animOn) tSec * 24f else 0f
            Matrix.translateM(modelMat, 0, el.x, el.y + el.h / 2f, el.z)
            Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)

            val isSel = el.id == curSel
            drawMesh(mesh, rgb, emissive, metal, alpha, if (isSel) 0.5f + pulse * 0.45f else 0f)
        }

        // 4. Volumetric additive spotlight beams
        if (graphics.depthEffects && graphics.mode != "performance") {
            beamMesh?.let { bm ->
                GLES30.glDepthMask(false)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
                val beamCount = if (graphics.mode == "advanced") 4 else 2
                for (i in 0 until beamCount) {
                    val side = if (i % 2 == 0) -1f else 1f
                    val bx = side * (6f + (i / 2) * 3.5f)
                    val sway = if (animOn) sin(tSec * 1.15f + i * 1.7f) * 16f else 0f
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, bx, 10.5f, -3.5f)
                    Matrix.rotateM(modelMat, 0, side * 18f + sway, 0f, 0f, 1f)
                    Matrix.rotateM(modelMat, 0, 14f, 1f, 0f, 0f)
                    val col = if (i % 2 == 0) accentRgb else secRgb
                    drawMesh(bm, col, 0.9f, 0.0f, 0.13f, 0f)
                }
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                GLES30.glDepthMask(true)
            }
        }

        GLES30.glDisableVertexAttribArray(aPos)
        GLES30.glDisableVertexAttribArray(aNorm)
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
            renderer.distance = (renderer.distance / detector.scaleFactor).coerceIn(7f, 48f)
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
                    renderer.pitchDeg = (renderer.pitchDeg + dy * 0.32f).coerceIn(4f, 86f)
                    prevX = event.x; prevY = event.y
                    if (hypot(event.x - downX, event.y - downY) > 12f) moved = true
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

    LaunchedEffect(cameraPreset, presetTrigger) {
        rendererHolder[0]?.applyPreset(cameraPreset)
    }

    AndroidView(
        factory = { ctx ->
            val r = AllStage3dRenderer(ctx) { hitId ->
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onSelectElement(hitId)
                }
            }
            r.design = design
            r.catalog = catalog
            r.selectedId = selectedId
            r.graphics = graphics
            r.applyPreset(cameraPreset)
            rendererHolder[0] = r
            InteractiveStageGLSurfaceView(ctx, r)
        },
        update = { view ->
            view.renderer.design = design
            view.renderer.catalog = catalog
            view.renderer.selectedId = selectedId
            view.renderer.graphics = graphics
        },
        modifier = modifier.fillMaxSize()
    )
}
