package com.allstarz.app.ui.profile3d

import android.content.Context
import android.graphics.Color as AndroidColor
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.allstarz.app.core.model.Avatar3dConfig
import com.allstarz.app.core.model.GraphicsSettingsState
import com.allstarz.app.ui.stage3d.MeshData
import com.allstarz.app.ui.stage3d.StageMeshBuilder
import com.allstarz.app.ui.stage3d.compileShaderProgram
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * 100% Native OpenGL ES 3.0 3D Avatar & Certification Trophy Renderer.
 * - Reuses crisp Phong + rim + emissive GLSL 300 es shaders (zero WebView / Three.js)
 * - 5 Outfits, 6 Hairstyles, 5 Accessories, Skin Tone & Neon Accent
 * - 3 Native Animations: Idle, Scène, Victoire
 * - Rotating 3D Disc Trophy: Bronze (25K), Argent (50K), Or (100K), Platine (500K), Diamant (2M)
 */
private val P3D_VERT = """#version 300 es
uniform mat4 uMVP;
uniform mat4 uModel;
in vec3 aPos;
in vec3 aNormal;
out vec3 vNormal;
out vec3 vWorldPos;
void main() {
    vec4 w = uModel * vec4(aPos, 1.0);
    vWorldPos = w.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    gl_Position = uMVP * vec4(aPos, 1.0);
}
""".trimIndent()

private val P3D_FRAG = """#version 300 es
precision mediump float;
uniform vec3 uColor;
uniform vec3 uRimColor;
uniform vec3 uEyePos;
uniform float uMetal;
uniform float uEmissive;
in vec3 vNormal;
in vec3 vWorldPos;
out vec4 fragColor;
void main() {
    vec3 N = normalize(vNormal);
    vec3 L1 = normalize(vec3(0.55, 0.85, 0.72));
    vec3 L2 = normalize(vec3(-0.7, 0.35, -0.5));
    vec3 V = normalize(uEyePos - vWorldPos);
    vec3 H = normalize(L1 + V);

    float d1 = max(dot(N, L1), 0.0);
    float d2 = max(dot(N, L2), 0.0);
    float spec = pow(max(dot(N, H), 0.0), mix(12.0, 72.0, uMetal)) * mix(0.20, 1.15, uMetal);
    float rim = pow(1.0 - max(dot(N, V), 0.0), 2.6) * 0.55;

    vec3 col = uColor * (0.28 + d1 * 0.82) + uRimColor * (d2 * 0.34 + rim) + vec3(1.0, 0.98, 0.94) * spec + uColor * uEmissive;
    fragColor = vec4(col, 1.0);
}
""".trimIndent()

private fun hexRgb(hex: String, fallback: Int): FloatArray {
    val c = runCatching { AndroidColor.parseColor(hex) }.getOrDefault(fallback)
    return floatArrayOf(AndroidColor.red(c) / 255f, AndroidColor.green(c) / 255f, AndroidColor.blue(c) / 255f)
}

private fun buildBox(w: Float, h: Float, d: Float): MeshData =
    StageMeshBuilder().apply { addBox(0f, 0f, 0f, w, h, d) }.build()

private fun buildCyl(rTop: Float, rBot: Float, h: Float, segs: Int = 20): MeshData =
    StageMeshBuilder().apply { addCylinder(0f, 0f, 0f, rTop, rBot, h, segs) }.build()

private fun buildRing(outerR: Float, innerR: Float, h: Float, segs: Int = 24): MeshData =
    StageMeshBuilder().apply { addRing(0f, 0f, 0f, outerR, innerR, h, segs) }.build()

private fun buildVertRing(r: Float, thick: Float, d: Float, segs: Int = 28): MeshData =
    StageMeshBuilder().apply { addVerticalRing(0f, 0f, 0f, r, thick, d, segs) }.build()

private class Avatar3dRenderer : GLSurfaceView.Renderer {
    @Volatile var config: Avatar3dConfig = Avatar3dConfig()
    @Volatile var graphics: GraphicsSettingsState = GraphicsSettingsState()
    @Volatile var userYawDeg: Float = 18f

    private var prog = 0
    private val vpMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private var startNs = System.nanoTime()

    private lateinit var headMesh: MeshData
    private lateinit var neckMesh: MeshData
    private lateinit var torsoMesh: MeshData
    private lateinit var shoulderMesh: MeshData
    private lateinit var armMesh: MeshData
    private lateinit var legMesh: MeshData
    private lateinit var shoeMesh: MeshData
    private lateinit var pedMesh: MeshData
    private lateinit var neonRingMesh: MeshData
    private lateinit var boxMesh: MeshData
    private lateinit var cylMesh: MeshData
    private lateinit var ringMesh: MeshData

    override fun onSurfaceCreated(gl: GL10?, cfg: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        prog = compileShaderProgram(P3D_VERT, P3D_FRAG)
        headMesh = buildCyl(0.28f, 0.25f, 0.50f, 20)
        neckMesh = buildCyl(0.11f, 0.12f, 0.16f, 14)
        torsoMesh = buildBox(0.76f, 0.94f, 0.40f)
        shoulderMesh = buildBox(0.96f, 0.26f, 0.42f)
        armMesh = buildCyl(0.10f, 0.11f, 0.80f, 14)
        legMesh = buildCyl(0.14f, 0.12f, 0.92f, 14)
        shoeMesh = buildBox(0.24f, 0.16f, 0.40f)
        pedMesh = buildCyl(0.95f, 1.05f, 0.18f, 28)
        neonRingMesh = buildRing(1.02f, 0.90f, 0.08f, 30)
        boxMesh = buildBox(1f, 1f, 1f)
        cylMesh = buildCyl(0.5f, 0.5f, 1f, 16)
        ringMesh = buildVertRing(0.5f, 0.10f, 0.16f, 22)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, w, h)
        Matrix.perspectiveM(projMat, 0, 38f, w.toFloat() / h.toFloat(), 0.5f, 40f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val t = if (graphics.advancedAnimations) ((System.nanoTime() - startNs) / 1e9).toFloat() else 0f
        val cfg = config
        val neon = hexRgb(cfg.neonAccentHex, 0xFF8B5CF6.toInt())
        val skin = hexRgb(cfg.skinToneHex, 0xFFC68642.toInt())

        GLES30.glClearColor(0.045f, 0.055f, 0.11f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val eyeX = 0f; val eyeY = 2.05f; val eyeZ = 5.4f
        Matrix.setLookAtM(viewMat, 0, eyeX, eyeY, eyeZ, 0f, 1.38f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        GLES30.glUseProgram(prog)
        val aPos = GLES30.glGetAttribLocation(prog, "aPos")
        val aNorm = GLES30.glGetAttribLocation(prog, "aNormal")
        val uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
        val uModel = GLES30.glGetUniformLocation(prog, "uModel")
        val uColor = GLES30.glGetUniformLocation(prog, "uColor")
        val uRim = GLES30.glGetUniformLocation(prog, "uRimColor")
        val uEye = GLES30.glGetUniformLocation(prog, "uEyePos")
        val uMetal = GLES30.glGetUniformLocation(prog, "uMetal")
        val uEmis = GLES30.glGetUniformLocation(prog, "uEmissive")

        GLES30.glUniform3f(uRim, neon[0], neon[1], neon[2])
        GLES30.glUniform3f(uEye, eyeX, eyeY, eyeZ)
        GLES30.glEnableVertexAttribArray(aPos)
        GLES30.glEnableVertexAttribArray(aNorm)

        fun draw(mesh: MeshData, rgb: FloatArray, metal: Float, emissive: Float) {
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(uMVP, 1, false, mvpMat, 0)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            GLES30.glUniform3f(uColor, rgb[0], rgb[1], rgb[2])
            GLES30.glUniform1f(uMetal, metal)
            GLES30.glUniform1f(uEmis, emissive)
            mesh.vertexBuffer.position(0)
            GLES30.glVertexAttribPointer(aPos, 3, GLES30.GL_FLOAT, false, 24, mesh.vertexBuffer)
            mesh.vertexBuffer.position(3)
            GLES30.glVertexAttribPointer(aNorm, 3, GLES30.GL_FLOAT, false, 24, mesh.vertexBuffer)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
        }

        // Animation parameters
        val breath = sin(t * 2.2f) * 0.035f
        val sway = when (cfg.animation) {
            "stage" -> sin(t * 3.8f) * 9f
            "victory" -> sin(t * 5.0f) * 5f
            else -> sin(t * 1.4f) * 2.2f
        }
        val autoSpin = when (cfg.animation) {
            "victory" -> t * 38f
            "stage" -> sin(t * 1.5f) * 20f
            else -> sin(t * 0.6f) * 10f
        }
        val bobY = when (cfg.animation) {
            "victory" -> kotlin.math.abs(sin(t * 4.8f)) * 0.14f
            "stage" -> kotlin.math.abs(sin(t * 3.8f)) * 0.06f
            else -> breath
        }

        val rootYaw = userYawDeg + autoSpin

        // Stage pedestal + neon ring
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, -0.09f, 0f)
        draw(pedMesh, floatArrayOf(0.11f, 0.13f, 0.20f), 0.72f, 0.0f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 0.02f, 0f)
        draw(neonRingMesh, neon, 0.2f, 0.95f)

        // Outfit palette (type-safe, zero unchecked casts)
        data class OutfitPalette(val top: FloatArray, val metal: Float, val pants: FloatArray, val shoes: FloatArray)
        val outfitPal = when (cfg.outfit) {
            "gala_suit" -> OutfitPalette(floatArrayOf(0.08f, 0.09f, 0.12f), 0.32f, floatArrayOf(0.07f, 0.08f, 0.11f), floatArrayOf(0.05f, 0.05f, 0.06f))
            "metallic_stage" -> OutfitPalette(floatArrayOf(0.80f, 0.84f, 0.92f), 0.95f, floatArrayOf(0.18f, 0.20f, 0.28f), neon)
            "cyber_night" -> OutfitPalette(floatArrayOf(0.11f, 0.10f, 0.22f), 0.65f, floatArrayOf(0.07f, 0.09f, 0.16f), neon)
            "varsity_retro" -> OutfitPalette(floatArrayOf(0.82f, 0.18f, 0.24f), 0.15f, floatArrayOf(0.15f, 0.22f, 0.38f), floatArrayOf(0.95f, 0.95f, 0.96f))
            else -> OutfitPalette(floatArrayOf(0.20f, 0.19f, 0.32f), 0.10f, floatArrayOf(0.13f, 0.15f, 0.20f), floatArrayOf(0.92f, 0.92f, 0.95f))
        }
        val topRgb = outfitPal.top
        val tMetal = outfitPal.metal
        val pRgb = outfitPal.pants
        val sRgb = outfitPal.shoes

        fun partTransform(tx: Float, ty: Float, tz: Float, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.rotateM(modelMat, 0, rootYaw, 0f, 1f, 0f)
            Matrix.translateM(modelMat, 0, tx, ty + bobY, tz)
            if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
            if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
            if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        }

        // Legs & shoes
        partTransform(-0.20f, 0.62f, 0f)
        draw(legMesh, pRgb, 0.15f, 0f)
        partTransform(0.20f, 0.62f, 0f)
        draw(legMesh, pRgb, 0.15f, 0f)

        partTransform(-0.20f, 0.10f, 0.08f)
        draw(shoeMesh, sRgb, 0.28f, if (cfg.outfit == "cyber_night" || cfg.outfit == "metallic_stage") 0.35f else 0f)
        partTransform(0.20f, 0.10f, 0.08f)
        draw(shoeMesh, sRgb, 0.28f, if (cfg.outfit == "cyber_night" || cfg.outfit == "metallic_stage") 0.35f else 0f)

        // Torso & shoulders
        partTransform(0f, 1.54f, 0f, rz = sway * 0.25f)
        draw(torsoMesh, topRgb, tMetal, if (cfg.outfit == "cyber_night") 0.12f else 0f)
        partTransform(0f, 1.93f, 0f, rz = sway * 0.35f)
        draw(shoulderMesh, if (cfg.outfit == "varsity_retro") floatArrayOf(0.95f, 0.94f, 0.90f) else topRgb, tMetal, 0f)

        // Outfit trim accent
        if (cfg.outfit == "cyber_night" || cfg.outfit == "metallic_stage" || cfg.outfit == "streetwear_hoodie") {
            partTransform(0f, 1.56f, 0.21f, rz = sway * 0.25f)
            Matrix.scaleM(modelMat, 0, 0.56f, 0.08f, 0.05f)
            draw(boxMesh, neon, 0.3f, 0.85f)
        } else if (cfg.outfit == "gala_suit") {
            partTransform(0f, 1.72f, 0.21f, rz = sway * 0.25f)
            Matrix.scaleM(modelMat, 0, 0.18f, 0.45f, 0.04f)
            draw(boxMesh, floatArrayOf(0.96f, 0.96f, 0.98f), 0.2f, 0f)
        }

        // Arms (animated per Idle / Scène / Victoire)
        val leftArmRz = when (cfg.animation) {
            "victory" -> 142f + sin(t * 5f) * 10f
            "stage" -> 32f + sin(t * 3.8f) * 18f
            else -> 12f + sin(t * 1.4f) * 3f
        }
        val rightArmRx = when (cfg.animation) {
            "stage" -> -65f + sin(t * 3.8f) * 12f
            "victory" -> -22f
            else -> if (cfg.accessory == "stage_mic") -42f else -6f
        }
        val rightArmRz = when (cfg.animation) {
            "victory" -> -142f - sin(t * 5f) * 10f
            "stage" -> -18f
            else -> -12f
        }

        partTransform(-0.56f, 1.58f, 0f, rz = leftArmRz)
        draw(armMesh, if (cfg.outfit == "varsity_retro") floatArrayOf(0.95f, 0.95f, 0.96f) else topRgb, tMetal, 0f)

        partTransform(0.56f, 1.58f, 0f, rx = rightArmRx, rz = rightArmRz)
        draw(armMesh, if (cfg.outfit == "varsity_retro") floatArrayOf(0.95f, 0.95f, 0.96f) else topRgb, tMetal, 0f)

        // Stage mic in right hand
        if (cfg.accessory == "stage_mic") {
            partTransform(0.56f, 1.55f, 0.34f, rx = 25f)
            Matrix.scaleM(modelMat, 0, 0.12f, 0.36f, 0.12f)
            draw(cylMesh, floatArrayOf(0.16f, 0.16f, 0.20f), 0.9f, 0f)
            partTransform(0.56f, 1.72f, 0.41f)
            Matrix.scaleM(modelMat, 0, 0.18f, 0.18f, 0.18f)
            draw(cylMesh, floatArrayOf(0.85f, 0.88f, 0.94f), 0.95f, 0.18f)
        }

        // Neck & Head
        partTransform(0f, 2.10f, 0f)
        draw(neckMesh, skin, 0.08f, 0f)
        partTransform(0f, 2.40f, 0f, ry = sway * 0.6f)
        draw(headMesh, skin, 0.08f, 0f)

        // Simple expressive eyes
        partTransform(-0.10f, 2.44f, 0.26f)
        Matrix.scaleM(modelMat, 0, 0.06f, 0.05f, 0.04f)
        draw(boxMesh, floatArrayOf(0.08f, 0.08f, 0.12f), 0.2f, 0f)
        partTransform(0.10f, 2.44f, 0.26f)
        Matrix.scaleM(modelMat, 0, 0.06f, 0.05f, 0.04f)
        draw(boxMesh, floatArrayOf(0.08f, 0.08f, 0.12f), 0.2f, 0f)

        // Hairstyles (6 complete models)
        val hairCol = floatArrayOf(0.10f, 0.08f, 0.08f)
        when (cfg.hairstyle) {
            "afro" -> {
                partTransform(0f, 2.66f, -0.02f)
                Matrix.scaleM(modelMat, 0, 0.82f, 0.48f, 0.78f)
                draw(cylMesh, hairCol, 0.05f, 0f)
            }
            "locks" -> {
                partTransform(0f, 2.64f, 0f)
                Matrix.scaleM(modelMat, 0, 0.64f, 0.22f, 0.62f)
                draw(cylMesh, hairCol, 0.08f, 0f)
                for (i in -2..2) {
                    partTransform(i * 0.14f, 2.34f, -0.26f)
                    Matrix.scaleM(modelMat, 0, 0.09f, 0.56f, 0.09f)
                    draw(cylMesh, hairCol, 0.08f, 0f)
                }
            }
            "bob" -> {
                partTransform(0f, 2.52f, -0.04f)
                Matrix.scaleM(modelMat, 0, 0.72f, 0.54f, 0.62f)
                draw(boxMesh, hairCol, 0.18f, 0f)
            }
            "mohawk" -> {
                partTransform(0f, 2.74f, 0f)
                Matrix.scaleM(modelMat, 0, 0.20f, 0.36f, 0.62f)
                draw(boxMesh, neon, 0.22f, 0.35f)
            }
            "bun" -> {
                partTransform(0f, 2.62f, 0f)
                Matrix.scaleM(modelMat, 0, 0.62f, 0.22f, 0.60f)
                draw(cylMesh, hairCol, 0.12f, 0f)
                partTransform(0f, 2.84f, -0.10f)
                Matrix.scaleM(modelMat, 0, 0.32f, 0.26f, 0.32f)
                draw(cylMesh, hairCol, 0.12f, 0f)
            }
            else -> { // taper
                partTransform(0f, 2.63f, 0f)
                Matrix.scaleM(modelMat, 0, 0.60f, 0.20f, 0.58f)
                draw(cylMesh, hairCol, 0.12f, 0f)
            }
        }

        // Accessories (5 complete models)
        when (cfg.accessory) {
            "sunglasses" -> {
                partTransform(0f, 2.45f, 0.29f)
                Matrix.scaleM(modelMat, 0, 0.54f, 0.14f, 0.08f)
                draw(boxMesh, floatArrayOf(0.04f, 0.04f, 0.07f), 0.96f, 0.05f)
            }
            "gold_chain" -> {
                partTransform(0f, 2.02f, 0.18f, rx = 70f)
                Matrix.scaleM(modelMat, 0, 0.42f, 0.42f, 0.22f)
                draw(ringMesh, floatArrayOf(0.96f, 0.78f, 0.18f), 0.96f, 0.18f)
            }
            "studio_headphones" -> {
                partTransform(-0.32f, 2.42f, 0f)
                Matrix.scaleM(modelMat, 0, 0.14f, 0.26f, 0.26f)
                draw(cylMesh, neon, 0.78f, 0.38f)
                partTransform(0.32f, 2.42f, 0f)
                Matrix.scaleM(modelMat, 0, 0.14f, 0.26f, 0.26f)
                draw(cylMesh, neon, 0.78f, 0.38f)
                partTransform(0f, 2.68f, 0f)
                Matrix.scaleM(modelMat, 0, 0.68f, 0.08f, 0.12f)
                draw(boxMesh, floatArrayOf(0.18f, 0.20f, 0.26f), 0.85f, 0f)
            }
            "cap" -> {
                partTransform(0f, 2.66f, 0f)
                Matrix.scaleM(modelMat, 0, 0.64f, 0.20f, 0.64f)
                draw(cylMesh, neon, 0.22f, 0.15f)
                partTransform(0f, 2.58f, 0.34f)
                Matrix.scaleM(modelMat, 0, 0.56f, 0.05f, 0.28f)
                draw(boxMesh, neon, 0.22f, 0.15f)
            }
        }

        GLES30.glDisableVertexAttribArray(aPos)
        GLES30.glDisableVertexAttribArray(aNorm)
    }
}

private class AvatarGLSurfaceView(context: Context, val renderer: Avatar3dRenderer) : GLSurfaceView(context) {
    private var prevX = 0f
    init {
        setEGLContextClientVersion(3)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                prevX = event.x
            }
            MotionEvent.ACTION_MOVE -> {
                renderer.userYawDeg += (event.x - prevX) * 0.65f
                prevX = event.x
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }
}

@Composable
fun AllStarzAvatar3dView(
    config: Avatar3dConfig,
    graphics: GraphicsSettingsState,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            val r = Avatar3dRenderer().apply {
                this.config = config
                this.graphics = graphics
            }
            AvatarGLSurfaceView(ctx, r)
        },
        update = { view ->
            view.renderer.config = config
            view.renderer.graphics = graphics
        },
        modifier = modifier.fillMaxSize()
    )
}

/**
 * Rotating 3D Disc Certification Trophy Renderer (Bronze / Argent / Or / Platine / Diamant).
 */
private class Trophy3dRenderer : GLSurfaceView.Renderer {
    @Volatile var tier: String = "bronze" // none | bronze | silver | gold | platinum | diamond
    @Volatile var userYaw: Float = 0f

    private var prog = 0
    private val vpMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private var startNs = System.nanoTime()

    private lateinit var discMesh: MeshData
    private lateinit var ringMesh: MeshData
    private lateinit var baseMesh: MeshData
    private lateinit var labelMesh: MeshData

    override fun onSurfaceCreated(gl: GL10?, cfg: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        prog = compileShaderProgram(P3D_VERT, P3D_FRAG)
        discMesh = buildVertRing(0.95f, 0.72f, 0.14f, 36)
        ringMesh = buildVertRing(1.04f, 0.08f, 0.18f, 36)
        baseMesh = buildBox(1.6f, 0.24f, 0.72f)
        labelMesh = buildVertRing(0.32f, 0.24f, 0.17f, 24)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width.coerceAtLeast(1), height.coerceAtLeast(1))
        Matrix.perspectiveM(projMat, 0, 38f, width.coerceAtLeast(1).toFloat() / height.coerceAtLeast(1).toFloat(), 0.5f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val t = ((System.nanoTime() - startNs) / 1e9).toFloat()
        val (discCol, rimCol, emis) = when (tier) {
            "diamond" -> Triple(floatArrayOf(0.56f, 0.92f, 1.0f), floatArrayOf(0.88f, 0.98f, 1.0f), 0.45f)
            "platinum" -> Triple(floatArrayOf(0.82f, 0.86f, 0.94f), floatArrayOf(0.65f, 0.80f, 1.0f), 0.20f)
            "gold" -> Triple(floatArrayOf(0.98f, 0.80f, 0.22f), floatArrayOf(1.0f, 0.90f, 0.45f), 0.22f)
            "silver" -> Triple(floatArrayOf(0.76f, 0.80f, 0.84f), floatArrayOf(0.92f, 0.94f, 0.98f), 0.08f)
            "bronze" -> Triple(floatArrayOf(0.80f, 0.50f, 0.28f), floatArrayOf(0.95f, 0.68f, 0.42f), 0.10f)
            else -> Triple(floatArrayOf(0.28f, 0.30f, 0.36f), floatArrayOf(0.52f, 0.56f, 0.66f), 0.02f)
        }

        GLES30.glClearColor(0.05f, 0.06f, 0.12f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val eyeX = 0f; val eyeY = 0.7f; val eyeZ = 4.2f
        Matrix.setLookAtM(viewMat, 0, eyeX, eyeY, eyeZ, 0f, 0.15f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        GLES30.glUseProgram(prog)
        val aPos = GLES30.glGetAttribLocation(prog, "aPos")
        val aNorm = GLES30.glGetAttribLocation(prog, "aNormal")
        val uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
        val uModel = GLES30.glGetUniformLocation(prog, "uModel")
        val uColor = GLES30.glGetUniformLocation(prog, "uColor")
        val uRim = GLES30.glGetUniformLocation(prog, "uRimColor")
        val uEye = GLES30.glGetUniformLocation(prog, "uEyePos")
        val uMetal = GLES30.glGetUniformLocation(prog, "uMetal")
        val uEmis = GLES30.glGetUniformLocation(prog, "uEmissive")

        GLES30.glUniform3f(uRim, rimCol[0], rimCol[1], rimCol[2])
        GLES30.glUniform3f(uEye, eyeX, eyeY, eyeZ)
        GLES30.glEnableVertexAttribArray(aPos)
        GLES30.glEnableVertexAttribArray(aNorm)

        fun draw(mesh: MeshData, rgb: FloatArray, metal: Float, emissive: Float) {
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(uMVP, 1, false, mvpMat, 0)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            GLES30.glUniform3f(uColor, rgb[0], rgb[1], rgb[2])
            GLES30.glUniform1f(uMetal, metal)
            GLES30.glUniform1f(uEmis, emissive)
            mesh.vertexBuffer.position(0)
            GLES30.glVertexAttribPointer(aPos, 3, GLES30.GL_FLOAT, false, 24, mesh.vertexBuffer)
            mesh.vertexBuffer.position(3)
            GLES30.glVertexAttribPointer(aNorm, 3, GLES30.GL_FLOAT, false, 24, mesh.vertexBuffer)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
        }

        val yaw = userYaw + t * 32f
        val bob = sin(t * 2.2f) * 0.06f

        Matrix.setIdentityM(modelMat, 0)
        Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
        Matrix.translateM(modelMat, 0, 0f, -1.0f, 0f)
        draw(baseMesh, floatArrayOf(0.08f, 0.09f, 0.13f), 0.78f, 0f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
        Matrix.translateM(modelMat, 0, 0f, 0.28f + bob, 0f)
        draw(discMesh, discCol, 0.96f, emis)
        draw(ringMesh, rimCol, 0.98f, emis + 0.18f)
        draw(labelMesh, floatArrayOf(0.08f, 0.09f, 0.14f), 0.55f, 0.04f)

        GLES30.glDisableVertexAttribArray(aPos)
        GLES30.glDisableVertexAttribArray(aNorm)
    }
}

@Composable
fun AllStarzTrophy3dView(
    tier: String,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            val r = Trophy3dRenderer().apply { this.tier = tier }
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(3)
                setRenderer(r)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                tag = r
            }
        },
        update = { view ->
            (view.tag as? Trophy3dRenderer)?.tier = tier
        },
        modifier = modifier.fillMaxSize()
    )
}
