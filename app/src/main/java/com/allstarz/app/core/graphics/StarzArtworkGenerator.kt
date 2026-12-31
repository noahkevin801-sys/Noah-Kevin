package com.allstarz.app.core.graphics

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 100% Native Kotlin Procedural Artwork Generator (Canvas & ImageBitmap).
 * Replaces every empty placeholder box in AllGram, AllX, AllTok, AllTub, Alltify, AllCharts
 * with deterministic, unique album covers, video thumbnails, backstage scenes & avatars.
 */
enum class ArtworkKind {
    COVER,
    THUMBNAIL,
    BACKSTAGE,
    PORTRAIT,
    CHART_BADGE,
    POST_COVER
}

private class SeededRng(seedKey: String) {
    private var state: Int = fnv1a(seedKey)

    private fun fnv1a(s: String): Int {
        var h = 0x811c9dc5.toInt()
        for (ch in s) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return if (h == 0) 0x45d9f3b else h
    }

    fun nextFloat(): Float {
        state += 0x6D2B79F5
        var t = (state xor (state ushr 15)) * (1 or state)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        val u = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
        return (u.toDouble() / 4294967296.0).toFloat()
    }

    fun range(min: Float, max: Float): Float = min + nextFloat() * (max - min)
    fun nextInt(bound: Int): Int = (nextFloat() * bound).toInt().coerceIn(0, bound - 1)
}

private data class PalettePair(val c1: Int, val c2: Int, val c3: Int)

private val ART_PALETTES = listOf(
    PalettePair(0xFF7C3AED.toInt(), 0xFFEC4899.toInt(), 0xFF0F172A.toInt()),
    PalettePair(0xFF0EA5E9.toInt(), 0xFF6366F1.toInt(), 0xFF090D16.toInt()),
    PalettePair(0xFF10B981.toInt(), 0xFF06B6D4.toInt(), 0xFF062020.toInt()),
    PalettePair(0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), 0xFF1E100B.toInt()),
    PalettePair(0xFFA855F7.toInt(), 0xFF38BDF8.toInt(), 0xFF0D0B1F.toInt()),
    PalettePair(0xFFF43F5E.toInt(), 0xFFF97316.toInt(), 0xFF180A12.toInt()),
    PalettePair(0xFF22D3EE.toInt(), 0xFF8B5CF6.toInt(), 0xFF07111E.toInt()),
    PalettePair(0xFFEAB308.toInt(), 0xFF14B8A6.toInt(), 0xFF111312.toInt())
)

private fun argbWithAlpha(argb: Int, alpha01: Float): Int {
    val a = (alpha01.coerceIn(0f, 1f) * 255f).toInt()
    return (argb and 0x00FFFFFF) or (a shl 24)
}

private fun parseColorOrNull(hex: String?): Int? {
    if (hex.isNullOrBlank()) return null
    return runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()
}

private fun blendRgb(a: Int, b: Int, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    val r = ((a shr 16 and 0xFF) * (1f - k) + (b shr 16 and 0xFF) * k).toInt()
    val g = ((a shr 8 and 0xFF) * (1f - k) + (b shr 8 and 0xFF) * k).toInt()
    val bl = ((a and 0xFF) * (1f - k) + (b and 0xFF) * k).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
}

/**
 * Generates a unique, crisp procedural ImageBitmap cached by key in Compose.
 */
fun generateArtworkBitmap(
    seed: String,
    title: String,
    subtitle: String = "",
    kind: ArtworkKind = ArtworkKind.COVER,
    accentHex: String? = null,
    secondaryHex: String? = null,
    widthPx: Int = 360,
    heightPx: Int = 360
): ImageBitmap {
    val safeW = widthPx.coerceIn(96, 720)
    val safeH = heightPx.coerceIn(96, 720)
    val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val rng = SeededRng("${seed}_${kind.name}_$title")

    val basePal = ART_PALETTES[rng.nextInt(ART_PALETTES.size)]
    val primary = parseColorOrNull(accentHex) ?: basePal.c1
    val secondary = parseColorOrNull(secondaryHex) ?: basePal.c2
    val deep = blendRgb(basePal.c3, primary, 0.14f)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val angle = rng.range(0f, 1f)

    // 1. Rich multi-stop backdrop gradient
    paint.shader = LinearGradient(
        0f, 0f,
        safeW * (0.4f + angle * 0.6f), safeH.toFloat(),
        intArrayOf(primary, secondary, deep),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, safeW.toFloat(), safeH.toFloat(), paint)

    // 2. Soft neon radial glows (bokeh / stage haze)
    val glowCount = if (kind == ArtworkKind.BACKSTAGE || kind == ArtworkKind.THUMBNAIL) 4 else 3
    for (i in 0 until glowCount) {
        val gx = rng.range(safeW * 0.1f, safeW * 0.9f)
        val gy = rng.range(safeH * 0.08f, safeH * 0.85f)
        val gr = rng.range(safeW * 0.25f, safeW * 0.62f)
        val col = if (i % 2 == 0) 0xFFFFFFFF.toInt() else if (i == 1) secondary else primary
        paint.shader = RadialGradient(
            gx, gy, gr,
            intArrayOf(argbWithAlpha(col, if (col == 0xFFFFFFFF.toInt()) 0.22f else 0.34f), 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(gx, gy, gr, paint)
    }
    paint.shader = null

    // 3. Kind-specific procedural art motif
    val cx = safeW / 2f
    val cy = safeH / 2f
    val minDim = minOf(safeW, safeH).toFloat()

    when (kind) {
        ArtworkKind.COVER -> {
            val style = rng.nextInt(3)
            if (style == 0) {
                // Vinyl / concentric neon rings
                paint.style = Paint.Style.STROKE
                for (r in 1..6) {
                    paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.08f + (r % 2) * 0.09f)
                    paint.strokeWidth = minDim * (0.008f + r * 0.002f)
                    canvas.drawCircle(cx, cy * 0.92f, minDim * (0.12f + r * 0.068f), paint)
                }
                paint.style = Paint.Style.FILL
                paint.color = argbWithAlpha(deep, 0.72f)
                canvas.drawCircle(cx, cy * 0.92f, minDim * 0.15f, paint)
                paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.85f)
                canvas.drawCircle(cx, cy * 0.92f, minDim * 0.035f, paint)
            } else if (style == 1) {
                // Geometric glass shards / prisms
                for (k in 0..5) {
                    val path = AndroidPath()
                    val sx = rng.range(0f, safeW.toFloat())
                    val sy = rng.range(0f, safeH.toFloat())
                    val rad = rng.range(minDim * 0.16f, minDim * 0.42f)
                    val sides = 3 + rng.nextInt(3)
                    val rot = rng.range(0f, 6.28f)
                    for (s in 0 until sides) {
                        val a = rot + s * (2f * PI.toFloat() / sides)
                        val px = sx + cos(a) * rad
                        val py = sy + sin(a) * rad
                        if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    paint.style = Paint.Style.FILL
                    paint.color = argbWithAlpha(if (k % 2 == 0) 0xFFFFFFFF.toInt() else primary, 0.12f + rng.range(0f, 0.14f))
                    canvas.drawPath(path, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 2f
                    paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.24f)
                    canvas.drawPath(path, paint)
                }
            } else {
                // Orbit soundwave arcs + horizon grid
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = minDim * 0.012f
                for (w in 0 until 5) {
                    val wave = AndroidPath()
                    val baseY = safeH * (0.28f + w * 0.11f)
                    val amp = minDim * (0.04f + rng.range(0.01f, 0.045f))
                    val freq = rng.range(2.2f, 4.5f)
                    val phase = rng.range(0f, 6.28f)
                    for (x in 0..safeW step 8) {
                        val t = x.toFloat() / safeW
                        val y = baseY + sin(t * PI.toFloat() * freq + phase) * amp
                        if (x == 0) wave.moveTo(x.toFloat(), y) else wave.lineTo(x.toFloat(), y)
                    }
                    paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.16f + (w % 2) * 0.18f)
                    canvas.drawPath(wave, paint)
                }
            }
        }

        ArtworkKind.BACKSTAGE -> {
            // Stage spotlights & crowd silhouettes
            val beamCount = 3
            for (b in 0 until beamCount) {
                val topX = safeW * (0.18f + b * 0.32f + rng.range(-0.05f, 0.05f))
                val beam = AndroidPath().apply {
                    moveTo(topX, 0f)
                    lineTo(topX - safeW * 0.24f, safeH.toFloat())
                    lineTo(topX + safeW * 0.22f, safeH.toFloat())
                    close()
                }
                paint.shader = LinearGradient(
                    topX, 0f, topX, safeH.toFloat(),
                    intArrayOf(argbWithAlpha(if (b == 1) 0xFFFFFFFF.toInt() else primary, 0.42f), 0x00000000),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(beam, paint)
            }
            paint.shader = null
            // Floor neon truss grid lines
            paint.strokeWidth = 2f
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.16f)
            for (g in -3..3) {
                canvas.drawLine(cx + g * (safeW * 0.06f), safeH * 0.56f, cx + g * (safeW * 0.19f), safeH.toFloat(), paint)
            }
            for (r in 0..4) {
                val ry = safeH * (0.60f + r * 0.09f)
                canvas.drawLine(0f, ry, safeW.toFloat(), ry, paint)
            }
            // Subtle crowd horizon circles
            paint.style = Paint.Style.FILL
            paint.color = argbWithAlpha(0xFF06070E.toInt(), 0.55f)
            val count = 18
            for (c in 0 until count) {
                val px = (c.toFloat() / (count - 1)) * safeW
                val rad = rng.range(safeW * 0.032f, safeW * 0.058f)
                canvas.drawCircle(px, safeH * 0.96f, rad, paint)
            }
        }

        ArtworkKind.THUMBNAIL -> {
            // Dynamic diagonal energy streaks + equalizer bar silhouette
            paint.style = Paint.Style.FILL
            val barCount = 22
            val barW = safeW / (barCount * 1.45f)
            val gap = (safeW - barW * barCount) / (barCount + 1)
            for (i in 0 until barCount) {
                val h = safeH * rng.range(0.14f, 0.52f)
                val x = gap + i * (barW + gap)
                val y = safeH * 0.62f - h / 2f
                paint.color = argbWithAlpha(if (i % 3 == 0) 0xFFFFFFFF.toInt() else secondary, rng.range(0.16f, 0.34f))
                canvas.drawRoundRect(RectF(x, y, x + barW, y + h), barW / 2f, barW / 2f, paint)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.25f)
            canvas.drawLine(0f, safeH * 0.16f, safeW.toFloat(), safeH * 0.84f, paint)
        }

        ArtworkKind.PORTRAIT -> {
            // Abstract silhouette + halo ring for artist avatars
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = minDim * 0.025f
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.32f)
            canvas.drawCircle(cx, cy * 0.9f, minDim * 0.38f, paint)

            paint.style = Paint.Style.FILL
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.88f)
            canvas.drawCircle(cx, cy * 0.78f, minDim * 0.19f, paint)
            canvas.drawOval(RectF(cx - minDim * 0.33f, cy * 1.02f, cx + minDim * 0.33f, safeH * 1.24f), paint)
        }

        ArtworkKind.CHART_BADGE -> {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = minDim * 0.03f
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.30f)
            canvas.drawCircle(cx, cy, minDim * 0.36f, paint)
            paint.style = Paint.Style.FILL
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.18f)
            canvas.drawCircle(cx, cy, minDim * 0.28f, paint)
        }

        ArtworkKind.POST_COVER -> {
            // Editorial magazine diagonals & crisp halftone accent lines
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.14f)
            for (d in -3..5) {
                val xOff = safeW * (d * 0.18f)
                canvas.drawLine(xOff, 0f, xOff + safeW * 0.35f, safeH.toFloat(), paint)
            }
            paint.style = Paint.Style.FILL
            paint.color = argbWithAlpha(primary, 0.22f)
            canvas.drawRoundRect(
                RectF(safeW * 0.56f, safeH * 0.14f, safeW * 0.92f, safeH * 0.52f),
                18f,
                18f,
                paint
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.28f)
            canvas.drawRoundRect(
                RectF(safeW * 0.56f, safeH * 0.14f, safeW * 0.92f, safeH * 0.52f),
                18f,
                18f,
                paint
            )
        }
    }

    // 4. Bottom contrast scrim for legible typography
    paint.style = Paint.Style.FILL
    paint.shader = LinearGradient(
        0f, safeH * 0.42f, 0f, safeH.toFloat(),
        intArrayOf(0x00000000, argbWithAlpha(0xFF04060D.toInt(), 0.78f)),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, safeH * 0.42f, safeW.toFloat(), safeH.toFloat(), paint)
    paint.shader = null

    // 5. Crisp typographic overlay (for covers, thumbnails, backstage cards)
    if (kind != ArtworkKind.PORTRAIT && title.isNotBlank()) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = (minDim * if (kind == ArtworkKind.THUMBNAIL) 0.105f else 0.115f).coerceIn(13f, 44f)
            setShadowLayer(8f, 0f, 2f, 0xAA000000.toInt())
        }
        val safeTitle = if (title.length > 22) title.take(21) + "…" else title
        val pad = minDim * 0.075f
        val yBase = safeH - pad - if (subtitle.isNotBlank()) textPaint.textSize * 0.85f else 0f
        canvas.drawText(safeTitle, pad, yBase, textPaint)

        if (subtitle.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.78f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = (textPaint.textSize * 0.56f).coerceIn(10f, 24f)
            }
            val safeSub = if (subtitle.length > 28) subtitle.take(27) + "…" else subtitle
            canvas.drawText(safeSub.uppercase(), pad, safeH - pad, subPaint)
        }
    }

    // 6. Subtle glass corner accent frame
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2f
    paint.color = argbWithAlpha(0xFFFFFFFF.toInt(), 0.18f)
    canvas.drawRect(1f, 1f, safeW - 1f, safeH - 1f, paint)

    return bmp.asImageBitmap()
}

@Composable
fun StarzGeneratedArtwork(
    seed: String,
    title: String,
    subtitle: String = "",
    kind: ArtworkKind = ArtworkKind.COVER,
    accentHex: String? = null,
    secondaryHex: String? = null,
    widthPx: Int = 360,
    heightPx: Int = 360,
    modifier: Modifier = Modifier
) {
    val bmp = remember(seed, title, subtitle, kind, accentHex, secondaryHex, widthPx, heightPx) {
        generateArtworkBitmap(seed, title, subtitle, kind, accentHex, secondaryHex, widthPx, heightPx)
    }
    Image(
        bitmap = bmp,
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
fun StarzGeneratedAvatar(
    seed: String,
    name: String,
    accentHex: String? = null,
    sizeDp: Dp = 40.dp,
    borderColor: Color = Color.White.copy(alpha = 0.55f),
    modifier: Modifier = Modifier
) {
    val bmp = remember(seed, name, accentHex) {
        generateArtworkBitmap(
            seed = "avatar_${seed}_$name",
            title = "",
            kind = ArtworkKind.PORTRAIT,
            accentHex = accentHex,
            widthPx = 160,
            heightPx = 160
        )
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .border(1.4.dp, borderColor, CircleShape)
    ) {
        Image(
            bitmap = bmp,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Real-time animated equalizer visualizer bar strip (for Alltify, AllX, AllGram, AllTub players).
 */
@Composable
fun StarzAnimatedEqualizer(
    isPlaying: Boolean,
    barColor: Color,
    barCount: Int = 10,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "starz_eq")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_pulse"
    )

    Canvas(modifier = modifier.clip(RoundedCornerShape(4.dp))) {
        val count = barCount.coerceAtLeast(3)
        val slotW = size.width / count
        val barW = (slotW * 0.58f).coerceAtLeast(2f)
        for (i in 0 until count) {
            val hNorm = if (isPlaying) {
                val wave1 = (sin(phase + i * 0.85f) + 1f) * 0.5f
                val wave2 = (sin(phase * 1.6f - i * 1.25f) + 1f) * 0.5f
                (0.18f + (wave1 * 0.52f + wave2 * 0.30f) * pulse).coerceIn(0.14f, 1f)
            } else {
                0.16f + ((i % 3) * 0.08f)
            }
            val barH = size.height * hNorm
            val x = i * slotW + (slotW - barW) / 2f
            val y = size.height - barH
            drawRoundRect(
                color = barColor.copy(alpha = if (isPlaying) 0.92f else 0.45f),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
