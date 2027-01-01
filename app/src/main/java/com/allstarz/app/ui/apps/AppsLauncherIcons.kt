package com.allstarz.app.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.DayWeekMonthPillButton
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.lot1.Lot1UiState

/**
 * 100% Native Jetpack Compose Canvas brand artwork for every mini-app tile
 * in the smartphone Apps launcher grid (faithful to the dark Liquid Glass preview).
 */
@Composable
fun StarzAppTileBadge(
    appId: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = w / 64f
        val sy = h / 64f
        val corner = CornerRadius(16f * sx, 16f * sy)

        fun px(x: Float, y: Float) = Offset(x * sx, y * sy)
        fun sz(sw: Float, sh: Float) = Size(sw * sx, sh * sy)

        when (appId) {
            "allgram" -> {
                drawRoundRect(Color(0xFF181222), cornerRadius = corner)
                val bubble = Path().apply {
                    moveTo(22f * sx, 17f * sy)
                    lineTo(42f * sx, 17f * sy)
                    quadraticTo(49f * sx, 17f * sy, 49f * sx, 24f * sy)
                    lineTo(49f * sx, 38f * sy)
                    quadraticTo(49f * sx, 45f * sy, 42f * sx, 45f * sy)
                    lineTo(27f * sx, 45f * sy)
                    lineTo(19f * sx, 50f * sy)
                    lineTo(19f * sx, 44.2f * sy)
                    quadraticTo(15f * sx, 42.6f * sy, 15f * sx, 38f * sy)
                    lineTo(15f * sx, 24f * sy)
                    quadraticTo(15f * sx, 17f * sy, 22f * sx, 17f * sy)
                    close()
                }
                drawPath(bubble, Color(0xFFEC4899), style = Stroke(width = 4f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(Color(0xFFFB923C), radius = 7f * sx, center = px(32f, 31f), style = Stroke(width = 3.6f * sx))
                drawCircle(Color(0xFFF472B6), radius = 2.3f * sx, center = px(41.5f, 23.5f))
            }

            "allx" -> {
                drawRoundRect(Color(0xFF090D16), cornerRadius = corner)
                drawLine(Color.White, px(19f, 18f), px(45f, 46f), strokeWidth = 4.6f * sx, cap = StrokeCap.Round)
                drawLine(Color.White, px(45f, 18f), px(19f, 46f), strokeWidth = 4.6f * sx, cap = StrokeCap.Round)
            }

            "alltok" -> {
                drawRoundRect(Color(0xFF09090B), cornerRadius = corner)
                // Rose shadow offset note
                val roseNote = Path().apply {
                    moveTo(37.5f * sx, 17f * sy)
                    lineTo(37.5f * sx, 39.5f * sy)
                    cubicTo(37.5f * sx, 44.5f * sy, 33.5f * sx, 48f * sy, 28.5f * sx, 48f * sy)
                    cubicTo(24f * sx, 48f * sy, 20.5f * sx, 44.5f * sy, 20.5f * sx, 40f * sy)
                }
                drawPath(roseNote, Color(0xFFF43F5E), style = Stroke(width = 4.2f * sx, cap = StrokeCap.Round))
                // Cyan main note
                val cyanNote = Path().apply {
                    moveTo(35.5f * sx, 16f * sy)
                    lineTo(35.5f * sx, 38.5f * sy)
                    cubicTo(35.5f * sx, 43.2f * sy, 31.8f * sx, 47f * sy, 27f * sx, 47f * sy)
                    cubicTo(22.2f * sx, 47f * sy, 18.5f * sx, 43.2f * sy, 18.5f * sx, 38.5f * sy)
                    cubicTo(18.5f * sx, 33.8f * sy, 22.2f * sx, 30f * sy, 27f * sx, 30f * sy)
                }
                drawPath(cyanNote, Color(0xFF22D3EE), style = Stroke(width = 4.5f * sx, cap = StrokeCap.Round))
                val flagCyan = Path().apply {
                    moveTo(35.5f * sx, 16f * sy)
                    quadraticTo(39f * sx, 23.5f * sy, 47f * sx, 25.5f * sy)
                }
                drawPath(flagCyan, Color(0xFF22D3EE), style = Stroke(width = 4.4f * sx, cap = StrokeCap.Round))
                val flagRose = Path().apply {
                    moveTo(37.5f * sx, 17.5f * sy)
                    quadraticTo(40.5f * sx, 24.5f * sy, 47.5f * sx, 26.5f * sy)
                }
                drawPath(flagRose, Color(0xFFF43F5E), style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round))
            }

            "alltub" -> {
                drawRoundRect(Color(0xFF2C0909), cornerRadius = corner)
                drawRoundRect(
                    color = Color(0xFFDC2626),
                    topLeft = px(13f, 20f),
                    size = sz(38f, 24f),
                    cornerRadius = CornerRadius(8f * sx, 8f * sy)
                )
                val tri = Path().apply {
                    moveTo(28f * sx, 26.5f * sy)
                    lineTo(39.5f * sx, 32f * sy)
                    lineTo(28f * sx, 37.5f * sy)
                    close()
                }
                drawPath(tri, Color.White)
            }

            "snap" -> {
                drawRoundRect(Color(0xFFFFFC00), cornerRadius = corner)
                val bolt = Path().apply {
                    moveTo(34f * sx, 12f * sy)
                    lineTo(18f * sx, 35f * sy)
                    lineTo(31f * sx, 35f * sy)
                    lineTo(29f * sx, 52f * sy)
                    lineTo(46f * sx, 28f * sy)
                    lineTo(33f * sx, 28f * sy)
                    close()
                }
                drawPath(bolt, Color(0xFF09090B))
            }

            "allwhats" -> {
                drawRoundRect(Color(0xFF075E54), cornerRadius = corner)
                drawCircle(Color(0xFF25D366), radius = 16.5f * sx, center = px(32f, 32f))
                val handset = Path().apply {
                    moveTo(25.5f * sx, 23.5f * sy)
                    cubicTo(27f * sx, 23.5f * sy, 28.4f * sx, 25.8f * sy, 29f * sx, 27.4f * sy)
                    cubicTo(29.3f * sx, 28.4f * sy, 27.8f * sx, 29.6f * sy, 27.8f * sx, 29.6f * sy)
                    cubicTo(29.2f * sx, 32.1f * sy, 31.4f * sx, 34.3f * sy, 33.9f * sx, 35.7f * sy)
                    cubicTo(33.9f * sx, 35.7f * sy, 35.1f * sx, 34.2f * sy, 36.1f * sx, 34.5f * sy)
                    cubicTo(37.7f * sx, 35.1f * sy, 40f * sx, 36.5f * sy, 40f * sx, 38f * sy)
                    cubicTo(40f * sx, 39.7f * sy, 38f * sx, 41f * sy, 36f * sx, 41f * sy)
                    cubicTo(30.8f * sx, 41f * sy, 23f * sx, 33.2f * sy, 23f * sx, 28f * sy)
                    cubicTo(23f * sx, 26f * sy, 24.3f * sx, 23.5f * sy, 25.5f * sx, 23.5f * sy)
                    close()
                }
                drawPath(handset, Color.White)
            }

            "allcord" -> {
                drawRoundRect(Color(0xFF5865F2), cornerRadius = corner)
                drawRoundRect(
                    color = Color.White,
                    topLeft = px(16.5f, 21.5f),
                    size = sz(31f, 21f),
                    cornerRadius = CornerRadius(10f * sx, 10f * sy)
                )
                drawCircle(Color(0xFF5865F2), radius = 3.2f * sx, center = px(26f, 32f))
                drawCircle(Color(0xFF5865F2), radius = 3.2f * sx, center = px(38f, 32f))
            }

            "alltify" -> {
                drawRoundRect(Color(0xFF150D30), cornerRadius = corner)
                val wave = Path().apply {
                    moveTo(16.5f * sx, 44f * sy)
                    lineTo(29f * sx, 16.5f * sy)
                    quadraticTo(31.5f * sx, 13.5f * sy, 33.5f * sx, 17f * sy)
                    lineTo(38f * sx, 35.5f * sy)
                }
                drawPath(wave, Color(0xFFC084FC), style = Stroke(width = 4.6f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(Color(0xFF38BDF8), radius = 5.5f * sx, center = px(34.5f, 40.5f))
                drawRoundRect(Color(0xFFE879F9), topLeft = px(43.5f, 24f), size = sz(3.6f, 17f), cornerRadius = CornerRadius(2f * sx, 2f * sy))
                drawRoundRect(Color(0xFF38BDF8), topLeft = px(49.5f, 19f), size = sz(3.6f, 24f), cornerRadius = CornerRadius(2f * sx, 2f * sy))
            }

            "allradio" -> {
                drawRoundRect(Color(0xFF0369A1), cornerRadius = corner)
                drawCircle(Color.White, radius = 4.8f * sx, center = px(32f, 32f))
                drawArc(
                    color = Color.White,
                    startAngle = 140f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = px(20f, 20f),
                    size = sz(24f, 24f),
                    style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White,
                    startAngle = -40f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = px(20f, 20f),
                    size = sz(24f, 24f),
                    style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.72f),
                    startAngle = 135f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = px(12f, 12f),
                    size = sz(40f, 40f),
                    style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.72f),
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = px(12f, 12f),
                    size = sz(40f, 40f),
                    style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round)
                )
            }

            "allcharts_nav" -> {
                drawRoundRect(Color(0xFF111111), cornerRadius = corner)
                drawRoundRect(Color.White, topLeft = px(15f, 34f), size = sz(9f, 16f), cornerRadius = CornerRadius(2.4f * sx, 2.4f * sy))
                drawRoundRect(Color(0xFFE11D48), topLeft = px(27.5f, 22f), size = sz(9f, 28f), cornerRadius = CornerRadius(2.4f * sx, 2.4f * sy))
                drawRoundRect(Color.White, topLeft = px(40f, 14f), size = sz(9f, 36f), cornerRadius = CornerRadius(2.4f * sx, 2.4f * sy))
            }

            "allstage_nav" -> {
                drawRoundRect(Color(0xFF070D1C), cornerRadius = corner)
                val deck = Path().apply {
                    moveTo(13f * sx, 44f * sy)
                    lineTo(22f * sx, 21f * sy)
                    lineTo(42f * sx, 21f * sy)
                    lineTo(51f * sx, 44f * sy)
                    close()
                }
                drawPath(deck, Color(0xFF0F1B33))
                drawPath(deck, Color(0xFF38BDF8), style = Stroke(width = 2.8f * sx, join = StrokeJoin.Round))
                drawLine(Color(0xFF38BDF8), px(18f, 38f), px(46f, 38f), strokeWidth = 2.8f * sx, cap = StrokeCap.Round)
                drawLine(Color(0xFFA855F7), px(23f, 21f), px(32f, 32f), strokeWidth = 2.6f * sx, cap = StrokeCap.Round)
                drawLine(Color(0xFFA855F7), px(41f, 21f), px(32f, 32f), strokeWidth = 2.6f * sx, cap = StrokeCap.Round)
                drawCircle(Color(0xFF38BDF8), radius = 3.2f * sx, center = px(32f, 14f))
            }

            "allticket_nav" -> {
                drawRoundRect(Color(0xFF026CDF), cornerRadius = corner)
                val ticket = Path().apply {
                    moveTo(17f * sx, 20f * sy)
                    lineTo(47f * sx, 20f * sy)
                    quadraticTo(50f * sx, 20f * sy, 50f * sx, 23f * sy)
                    lineTo(50f * sx, 28f * sy)
                    cubicTo(46.5f * sx, 28f * sy, 45f * sx, 29.8f * sy, 45f * sx, 32f * sy)
                    cubicTo(45f * sx, 34.2f * sy, 46.5f * sx, 36f * sy, 50f * sx, 36f * sy)
                    lineTo(50f * sx, 41f * sy)
                    quadraticTo(50f * sx, 44f * sy, 47f * sx, 44f * sy)
                    lineTo(17f * sx, 44f * sy)
                    quadraticTo(14f * sx, 44f * sy, 14f * sx, 41f * sy)
                    lineTo(14f * sx, 36f * sy)
                    cubicTo(17.5f * sx, 36f * sy, 19f * sx, 34.2f * sy, 19f * sx, 32f * sy)
                    cubicTo(19f * sx, 29.8f * sy, 17.5f * sx, 28f * sy, 14f * sx, 28f * sy)
                    lineTo(14f * sx, 23f * sy)
                    quadraticTo(14f * sx, 20f * sy, 17f * sx, 20f * sy)
                    close()
                }
                drawPath(ticket, Color.White)
                // Star emblem in middle
                val star = Path().apply {
                    moveTo(32f * sx, 25.5f * sy)
                    lineTo(34f * sx, 29.8f * sy)
                    lineTo(38.6f * sx, 30.4f * sy)
                    lineTo(35.2f * sx, 33.6f * sy)
                    lineTo(36.1f * sx, 38.2f * sy)
                    lineTo(32f * sx, 36f * sy)
                    lineTo(27.9f * sx, 38.2f * sy)
                    lineTo(28.8f * sx, 33.6f * sy)
                    lineTo(25.4f * sx, 30.4f * sy)
                    lineTo(30f * sx, 29.8f * sy)
                    close()
                }
                drawPath(star, Color(0xFF026CDF))
            }

            "allbank" -> {
                drawRoundRect(Color(0xFF090D16), cornerRadius = corner)
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = px(13f, 20f),
                    size = sz(38f, 24f),
                    cornerRadius = CornerRadius(5f * sx, 5f * sy),
                    style = Stroke(width = 3f * sx)
                )
                drawLine(Color(0xFF38BDF8), px(13f, 28f), px(51f, 28f), strokeWidth = 3f * sx)
                drawRoundRect(Color(0xFF34D399), topLeft = px(19f, 34f), size = sz(11f, 4.5f), cornerRadius = CornerRadius(2f * sx, 2f * sy))
            }

            "alldeals" -> {
                drawRoundRect(Color(0xFF0F172A), cornerRadius = corner)
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = px(14f, 22f),
                    size = sz(36f, 24f),
                    cornerRadius = CornerRadius(5f * sx, 5f * sy),
                    style = Stroke(width = 3.2f * sx)
                )
                val handle = Path().apply {
                    moveTo(25f * sx, 22f * sy)
                    lineTo(25f * sx, 17.5f * sy)
                    quadraticTo(25f * sx, 15.5f * sy, 27.5f * sx, 15.5f * sy)
                    lineTo(36.5f * sx, 15.5f * sy)
                    quadraticTo(39f * sx, 15.5f * sy, 39f * sx, 17.5f * sy)
                    lineTo(39f * sx, 22f * sy)
                }
                drawPath(handle, Color(0xFF38BDF8), style = Stroke(width = 3.2f * sx))
                drawLine(Color(0xFF34D399), px(14f, 33f), px(50f, 33f), strokeWidth = 3f * sx)
            }

            "brands" -> {
                drawRoundRect(Color(0xFF0B0B0C), cornerRadius = corner)
                val diamond = Path().apply {
                    moveTo(32f * sx, 14f * sy)
                    lineTo(48f * sx, 32f * sy)
                    lineTo(32f * sx, 50f * sy)
                    lineTo(16f * sx, 32f * sy)
                    close()
                }
                drawPath(diamond, Color(0xFFE5C07B), style = Stroke(width = 3.2f * sx, join = StrokeJoin.Round))
                drawCircle(Color(0xFFE5C07B), radius = 5f * sx, center = px(32f, 32f))
            }

            "forbes" -> {
                drawRoundRect(Color(0xFFFAF8F5), cornerRadius = corner)
                val fStem = Path().apply {
                    moveTo(21f * sx, 16f * sy)
                    lineTo(44f * sx, 16f * sy)
                    lineTo(44f * sx, 22f * sy)
                    lineTo(28f * sx, 22f * sy)
                    lineTo(28f * sx, 30f * sy)
                    lineTo(40f * sx, 30f * sy)
                    lineTo(40f * sx, 36f * sy)
                    lineTo(28f * sx, 36f * sy)
                    lineTo(28f * sx, 48f * sy)
                    lineTo(21f * sx, 48f * sy)
                    close()
                }
                drawPath(fStem, Color(0xFF111111))
            }

            "allindustry" -> {
                drawRoundRect(Color(0xFF0A66C2), cornerRadius = corner)
                drawRoundRect(Color.White, topLeft = px(17.5f, 26f), size = sz(6f, 20f), cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy))
                drawCircle(Color.White, radius = 3.5f * sx, center = px(20.5f, 19f))
                val nShape = Path().apply {
                    moveTo(29.5f * sx, 26f * sy)
                    lineTo(35f * sx, 26f * sy)
                    lineTo(35f * sx, 29f * sy)
                    cubicTo(36.8f * sx, 26.8f * sy, 39.2f * sx, 25.5f * sy, 42.2f * sx, 25.5f * sy)
                    cubicTo(46.8f * sx, 25.5f * sy, 48.5f * sx, 28.5f * sy, 48.5f * sx, 33.5f * sy)
                    lineTo(48.5f * sx, 46f * sy)
                    lineTo(42.5f * sx, 46f * sy)
                    lineTo(42.5f * sx, 35f * sy)
                    cubicTo(42.5f * sx, 32.5f * sy, 41.3f * sx, 31f * sy, 39.2f * sx, 31f * sy)
                    cubicTo(37f * sx, 31f * sy, 35.5f * sx, 32.5f * sy, 35.5f * sx, 35f * sy)
                    lineTo(35.5f * sx, 46f * sy)
                    lineTo(29.5f * sx, 46f * sy)
                    close()
                }
                drawPath(nShape, Color.White)
            }

            "allawards" -> {
                drawRoundRect(Color(0xFF1C1508), cornerRadius = corner)
                val crown = Path().apply {
                    moveTo(18f * sx, 41f * sy)
                    lineTo(14f * sx, 22f * sy)
                    lineTo(25f * sx, 30f * sy)
                    lineTo(32f * sx, 16f * sy)
                    lineTo(39f * sx, 30f * sy)
                    lineTo(50f * sx, 22f * sy)
                    lineTo(46f * sx, 41f * sy)
                    close()
                }
                drawPath(crown, Color(0xFFFBBF24))
                drawRoundRect(Color(0xFFF59E0B), topLeft = px(18f, 44f), size = sz(28f, 4.5f), cornerRadius = CornerRadius(2f * sx, 2f * sy))
            }

            "igoogle" -> {
                drawRoundRect(Color.White, cornerRadius = corner)
                drawCircle(Color(0xFF4285F4), radius = 12f * sx, center = px(28f, 28f), style = Stroke(width = 4.5f * sx))
                drawLine(Color(0xFFEA4335), px(37f, 37f), px(48f, 48f), strokeWidth = 4.8f * sx, cap = StrokeCap.Round)
                drawCircle(Color(0xFFFBBC05), radius = 4.2f * sx, center = px(28f, 28f))
            }

            "allgpt" -> {
                drawRoundRect(Color(0xFF0F1115), cornerRadius = corner)
                drawCircle(Color(0xFF10A37F), radius = 16.5f * sx, center = px(32f, 32f), style = Stroke(width = 3.4f * sx))
                val spark = Path().apply {
                    moveTo(32f * sx, 19f * sy)
                    lineTo(35.6f * sx, 28.4f * sy)
                    lineTo(45f * sx, 32f * sy)
                    lineTo(35.6f * sx, 35.6f * sy)
                    lineTo(32f * sx, 45f * sy)
                    lineTo(28.4f * sx, 35.6f * sy)
                    lineTo(19f * sx, 32f * sy)
                    lineTo(28.4f * sx, 28.4f * sy)
                    close()
                }
                drawPath(spark, Color(0xFF10A37F))
            }

            "allpress" -> {
                drawRoundRect(Color(0xFF18181B), cornerRadius = corner)
                drawRoundRect(Color(0xFFFACC15), topLeft = px(15f, 16f), size = sz(34f, 32f), cornerRadius = CornerRadius(6f * sx, 6f * sy))
                drawRoundRect(Color(0xFF09090B), topLeft = px(20f, 22f), size = sz(18f, 4f), cornerRadius = CornerRadius(2f * sx, 2f * sy))
                drawRoundRect(Color(0xFF09090B), topLeft = px(20f, 29f), size = sz(24f, 3.5f), cornerRadius = CornerRadius(1.7f * sx, 1.7f * sy))
                drawRoundRect(Color(0xFF09090B), topLeft = px(20f, 36f), size = sz(20f, 3.5f), cornerRadius = CornerRadius(1.7f * sx, 1.7f * sy))
            }

            "alldrama" -> {
                drawRoundRect(Color(0xFF2B0812), cornerRadius = corner)
                val bell = Path().apply {
                    moveTo(22f * sx, 38f * sy)
                    lineTo(42f * sx, 38f * sy)
                    lineTo(40f * sx, 34f * sy)
                    lineTo(40f * sx, 27f * sy)
                    cubicTo(40f * sx, 21f * sy, 36.5f * sx, 17f * sy, 32f * sx, 17f * sy)
                    cubicTo(27.5f * sx, 17f * sy, 24f * sx, 21f * sy, 24f * sx, 27f * sy)
                    lineTo(24f * sx, 34f * sy)
                    close()
                }
                drawPath(bell, Color(0xFFEF4444))
                drawCircle(Color(0xFFFCA5A5), radius = 3.2f * sx, center = px(32f, 42.5f))
                drawCircle(Color(0xFFFACC15), radius = 4f * sx, center = px(44.5f, 19.5f))
            }

            "allfeat" -> {
                drawRoundRect(Color(0xFF082F49), cornerRadius = corner)
                drawCircle(Color(0xFF0EA5E9).copy(alpha = 0.25f), radius = 19f * sx, center = px(32f, 32f))
                // Left mic capsule
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = px(18f, 18f),
                    size = sz(9f, 15f),
                    cornerRadius = CornerRadius(4.5f * sx, 4.5f * sy)
                )
                drawLine(Color(0xFF38BDF8), px(22.5f, 33f), px(22.5f, 43f), strokeWidth = 3f * sx, cap = StrokeCap.Round)
                drawLine(Color(0xFF38BDF8), px(18.5f, 43f), px(26.5f, 43f), strokeWidth = 2.8f * sx, cap = StrokeCap.Round)
                // Right mic capsule
                drawRoundRect(
                    color = Color(0xFF60A5FA),
                    topLeft = px(37f, 21f),
                    size = sz(9f, 15f),
                    cornerRadius = CornerRadius(4.5f * sx, 4.5f * sy)
                )
                drawLine(Color(0xFF60A5FA), px(41.5f, 36f), px(41.5f, 46f), strokeWidth = 3f * sx, cap = StrokeCap.Round)
                drawLine(Color(0xFF60A5FA), px(37.5f, 46f), px(45.5f, 46f), strokeWidth = 2.8f * sx, cap = StrokeCap.Round)
                // Intertwined studio soundwave
                val linkWave = Path().apply {
                    moveTo(27f * sx, 25f * sy)
                    cubicTo(30.5f * sx, 19f * sy, 33.5f * sx, 33f * sy, 37f * sx, 28f * sy)
                }
                drawPath(linkWave, Color(0xFFA5F3FC), style = Stroke(width = 2.8f * sx, cap = StrokeCap.Round))
            }

            "starzmerch" -> {
                drawRoundRect(Color(0xFF2E1065), cornerRadius = corner)
                // Stylized hoodie silhouette
                val hoodie = Path().apply {
                    moveTo(24f * sx, 18f * sy)
                    quadraticTo(32f * sx, 14f * sy, 40f * sx, 18f * sy)
                    lineTo(49f * sx, 25f * sy)
                    lineTo(45f * sx, 35f * sy)
                    lineTo(41f * sx, 32f * sy)
                    lineTo(41f * sx, 48f * sy)
                    lineTo(23f * sx, 48f * sy)
                    lineTo(23f * sx, 32f * sy)
                    lineTo(19f * sx, 35f * sy)
                    lineTo(15f * sx, 25f * sy)
                    close()
                }
                drawPath(hoodie, Color(0xFFC084FC))
                drawPath(hoodie, Color(0xFFF472B6), style = Stroke(width = 2.4f * sx, join = StrokeJoin.Round))
                // Creator price tag emblem
                drawCircle(Color(0xFFEC4899), radius = 4.6f * sx, center = px(32f, 34f))
                drawCircle(Color.White, radius = 1.6f * sx, center = px(32f, 34f))
            }

            "starzluxe" -> {
                drawRoundRect(Color(0xFF1C1406), cornerRadius = corner)
                // Faceted golden luxury diamond
                val crownTop = Path().apply {
                    moveTo(21f * sx, 18f * sy)
                    lineTo(43f * sx, 18f * sy)
                    lineTo(50f * sx, 28f * sy)
                    lineTo(32f * sx, 49f * sy)
                    lineTo(14f * sx, 28f * sy)
                    close()
                }
                drawPath(crownTop, Color(0xFFF59E0B).copy(alpha = 0.28f))
                drawPath(crownTop, Color(0xFFFACC15), style = Stroke(width = 3f * sx, join = StrokeJoin.Round))
                drawLine(Color(0xFFFDE047), px(14f, 28f), px(50f, 28f), strokeWidth = 2.4f * sx)
                drawLine(Color(0xFFFDE047), px(25f, 18f), px(32f, 49f), strokeWidth = 2f * sx)
                drawLine(Color(0xFFFDE047), px(39f, 18f), px(32f, 49f), strokeWidth = 2f * sx)
            }

            "starzagency" -> {
                drawRoundRect(Color(0xFF0F172A), cornerRadius = corner)
                // Metallic executive briefcase
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = px(14f, 23f),
                    size = sz(36f, 24f),
                    cornerRadius = CornerRadius(5f * sx, 5f * sy)
                )
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = px(14f, 23f),
                    size = sz(36f, 24f),
                    cornerRadius = CornerRadius(5f * sx, 5f * sy),
                    style = Stroke(width = 2.6f * sx)
                )
                val handle = Path().apply {
                    moveTo(25f * sx, 23f * sy)
                    lineTo(25f * sx, 17.5f * sy)
                    quadraticTo(25f * sx, 15.5f * sy, 27.5f * sx, 15.5f * sy)
                    lineTo(36.5f * sx, 15.5f * sy)
                    quadraticTo(39f * sx, 15.5f * sy, 39f * sx, 17.5f * sy)
                    lineTo(39f * sx, 23f * sy)
                }
                drawPath(handle, Color(0xFFCBD5E1), style = Stroke(width = 2.8f * sx))
                // VIP star emblem
                val vipStar = Path().apply {
                    moveTo(32f * sx, 28f * sy)
                    lineTo(34f * sx, 33f * sy)
                    lineTo(39f * sx, 33.5f * sy)
                    lineTo(35.2f * sx, 37f * sy)
                    lineTo(36.3f * sx, 42f * sy)
                    lineTo(32f * sx, 39.3f * sy)
                    lineTo(27.7f * sx, 42f * sy)
                    lineTo(28.8f * sx, 37f * sy)
                    lineTo(25f * sx, 33.5f * sy)
                    lineTo(30f * sx, 33f * sy)
                    close()
                }
                drawPath(vipStar, Color(0xFF38BDF8))
            }

            else -> {
                drawRoundRect(Color(0xFF1E293B), cornerRadius = corner)
                drawCircle(Color(0xFF38BDF8), radius = 12f * sx, center = px(32f, 32f))
            }
        }
    }
}

/**
 * Circular golden Trophy icon drawn natively via Compose Canvas for the top shortcut button.
 */
@Composable
fun ShortcutTrophyBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val cup = Path().apply {
            moveTo(7f * sx, 4.5f * sy)
            lineTo(17f * sx, 4.5f * sy)
            lineTo(16f * sx, 11.5f * sy)
            cubicTo(15.6f * sx, 14.3f * sy, 13.9f * sx, 15.8f * sy, 12f * sx, 15.8f * sy)
            cubicTo(10.1f * sx, 15.8f * sy, 8.4f * sx, 14.3f * sy, 8f * sx, 11.5f * sy)
            close()
        }
        drawPath(cup, Color(0xFFFACC15))
        drawArc(
            color = Color(0xFFF59E0B),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(4.2f * sx, 5.5f * sy),
            size = Size(3.6f * sx, 5.6f * sy),
            style = Stroke(width = 1.8f * sx, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFF59E0B),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(16.2f * sx, 5.5f * sy),
            size = Size(3.6f * sx, 5.6f * sy),
            style = Stroke(width = 1.8f * sx, cap = StrokeCap.Round)
        )
        drawRect(Color(0xFFF59E0B), topLeft = Offset(10.6f * sx, 15.8f * sy), size = Size(2.8f * sx, 3.2f * sy))
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(7.5f * sx, 18.8f * sy),
            size = Size(9f * sx, 2.6f * sy),
            cornerRadius = CornerRadius(1.2f * sx, 1.2f * sy)
        )
    }
}

/**
 * Circular blue Airplane icon drawn natively via Compose Canvas for the top AllTicket shortcut button.
 */
@Composable
fun ShortcutPlaneBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val plane = Path().apply {
            moveTo(20.5f * sx, 3.5f * sy)
            lineTo(15.2f * sx, 11.4f * sy)
            lineTo(18.5f * sx, 19.5f * sy)
            lineTo(16.2f * sx, 20.5f * sy)
            lineTo(12.2f * sx, 14.3f * sy)
            lineTo(8.5f * sx, 17.8f * sy)
            lineTo(8.8f * sx, 20.8f * sy)
            lineTo(6.9f * sx, 21.5f * sy)
            lineTo(5.6f * sx, 18.4f * sy)
            lineTo(2.5f * sx, 17.1f * sy)
            lineTo(3.2f * sx, 15.2f * sy)
            lineTo(6.2f * sx, 15.5f * sy)
            lineTo(9.7f * sx, 11.8f * sy)
            lineTo(3.5f * sx, 7.8f * sy)
            lineTo(4.5f * sx, 5.5f * sy)
            lineTo(12.6f * sx, 8.8f * sy)
            close()
        }
        drawPath(plane, Color(0xFF38BDF8))
    }
}

/**
 * Native Liquid Glass "Succès & Certifications" modal displayed directly inside Apps.
 */
@Composable
fun AchievementsSuccessModal(
    gameState: AllStarzGameState,
    lot1State: Lot1UiState,
    onOpenAwards: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStarzPalette.current
    val totalStreams = remember(gameState.songs) { gameState.songs.sumOf { it.totalStreams } }
    val trophiesWon = remember(gameState.awardWins) { gameState.awardWins.count { it.won } }
    val missions = lot1State.missions

    val certs = listOf(
        Triple("Disque de Bronze", 25_000L, Color(0xFFD97706)),
        Triple("Disque d'Argent", 50_000L, Color(0xFFCBD5E1)),
        Triple("Disque d'Or", 100_000L, Color(0xFFFACC15)),
        Triple("Disque de Platine", 500_000L, Color(0xFF93C5FD)),
        Triple("Disque de Diamant", 2_000_000L, Color(0xFF67E8F9))
    )
    val unlockedCerts = certs.count { totalStreams >= it.second }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Succès & Palmarès",
                                color = p.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "$unlockedCerts/5 certifications · $trophiesWon trophée(s) · ${missions.count { it.completed }}/${missions.size} jalons",
                                color = p.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassSubtleBorder, CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon(name = "close", tint = p.textPrimary, size = 16.dp)
                        }
                    }

                    // 3 KPI chips
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("Streams", Lot1Catalog.formatCompactNumber(totalStreams), p.accentSky),
                            Triple("Trophées", "$trophiesWon", Color(0xFFFACC15)),
                            Triple("Concerts", "${gameState.tours.sumOf { it.stops.size }}", p.accentEmerald)
                        ).forEach { (lbl, valTxt, col) ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(valTxt, color = col, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(lbl, color = p.textMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    Text("Certifications RIAA / SNEP", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    certs.forEach { (title, goal, col) ->
                        val unlocked = totalStreams >= goal
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 15.dp,
                            priority = unlocked,
                            contentPadding = PaddingValues(11.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (unlocked) col.copy(alpha = 0.24f) else p.statTrackBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon(
                                        name = if (unlocked) "trophy" else "lock",
                                        tint = if (unlocked) col else p.textMuted,
                                        size = 15.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, color = if (unlocked) p.textPrimary else p.textMuted, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${Lot1Catalog.formatCompactNumber(goal)} écoutes cumulées", color = p.textMuted, fontSize = 10.sp)
                                }
                                Text(
                                    text = if (unlocked) "Débloqué" else "${((totalStreams.toDouble() / goal.toDouble()) * 100.0).toInt().coerceIn(0, 99)}%",
                                    color = if (unlocked) col else p.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (gameState.awardWins.isNotEmpty()) {
                        Text("Cérémonies & Prix", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        gameState.awardWins.take(6).forEach { win ->
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${win.ceremonyName} (${win.year})", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(win.categoryName, color = p.textMuted, fontSize = 10.sp)
                                    }
                                    Text(
                                        text = if (win.won) "Gagné" else "Nommé",
                                        color = if (win.won) Color(0xFFFACC15) else p.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    Text("Jalons de Carrière", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    missions.forEach { m ->
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 14.dp,
                            priority = m.completed,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(m.title, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(m.description, color = p.textMuted, fontSize = 10.sp)
                                }
                                Text(
                                    text = if (m.completed) "Atteint" else "${Lot1Catalog.formatCompactNumber(m.currentValue)}/${Lot1Catalog.formatCompactNumber(m.targetValue)}",
                                    color = if (m.completed) p.accentEmerald else p.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    DayWeekMonthPillButton(
                        text = "Ouvrir AllAwards",
                        onClick = {
                            onDismiss()
                            onOpenAwards()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.size(2.dp))
                }
            }
        }
    }
}
