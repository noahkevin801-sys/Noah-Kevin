package com.allstarz.app.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Exact 24x24 vector stroke icons ported 1:1 from `svgIcon()` in `script.js` lines 5580-5654.
 */
@Composable
fun StarzIcon(
    name: String,
    tint: Color,
    size: Dp = 21.dp,
    strokeWidthDp: Float = 2f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val stroke = Stroke(
            width = strokeWidthDp * sx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)

        when (name) {
            "home" -> {
                val path = Path().apply {
                    moveTo(3f * sx, 10.5f * sy)
                    lineTo(12f * sx, 3f * sy)
                    lineTo(21f * sx, 10.5f * sy)
                    lineTo(21f * sx, 20f * sy)
                    quadraticTo(21f * sx, 21f * sy, 20f * sx, 21f * sy)
                    lineTo(15f * sx, 21f * sy)
                    lineTo(15f * sx, 15f * sy)
                    lineTo(9f * sx, 15f * sy)
                    lineTo(9f * sx, 21f * sy)
                    lineTo(4f * sx, 21f * sy)
                    quadraticTo(3f * sx, 21f * sy, 3f * sx, 20f * sy)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }

            "mic" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(9f, 2f),
                    size = Size(6f * sx, 11f * sy),
                    cornerRadius = CornerRadius(3f * sx, 3f * sy),
                    style = stroke
                )
                val arc = Path().apply {
                    moveTo(5f * sx, 10f * sy)
                    lineTo(5f * sx, 12f * sy)
                    cubicTo(5f * sx, 15.86f * sy, 8.13f * sx, 19f * sy, 12f * sx, 19f * sy)
                    cubicTo(15.87f * sx, 19f * sy, 19f * sx, 15.86f * sy, 19f * sx, 12f * sy)
                    lineTo(19f * sx, 10f * sy)
                }
                drawPath(arc, tint, style = stroke)
                drawLine(tint, pt(12f, 19f), pt(12f, 22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(8f, 22f), pt(16f, 22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "bar" -> {
                drawLine(tint, pt(18f, 20f), pt(18f, 10f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(12f, 20f), pt(12f, 4f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(6f, 20f), pt(6f, 14f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "smartphone" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(5f, 2f),
                    size = Size(14f * sx, 20f * sy),
                    cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
                    style = stroke
                )
                drawCircle(color = tint, radius = 1.1f * sx, center = pt(12f, 18f))
            }

            "settings" -> {
                drawCircle(tint, radius = 3.2f * sx, center = pt(12f, 12f), style = stroke)
                drawCircle(tint, radius = 7.4f * sx, center = pt(12f, 12f), style = stroke)
                val angles = listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)
                angles.forEach { deg ->
                    val rad = Math.toRadians(deg.toDouble())
                    val x1 = 12f + (7.4f * kotlin.math.cos(rad)).toFloat()
                    val y1 = 12f + (7.4f * kotlin.math.sin(rad)).toFloat()
                    val x2 = 12f + (9.8f * kotlin.math.cos(rad)).toFloat()
                    val y2 = 12f + (9.8f * kotlin.math.sin(rad)).toFloat()
                    drawLine(tint, pt(x1, y1), pt(x2, y2), strokeWidth = stroke.width * 1.15f, cap = StrokeCap.Round)
                }
            }

            "chat" -> {
                val path = Path().apply {
                    moveTo(21f * sx, 15f * sy)
                    quadraticTo(21f * sx, 17f * sy, 19f * sx, 17f * sy)
                    lineTo(7f * sx, 17f * sy)
                    lineTo(3f * sx, 21f * sy)
                    lineTo(3f * sx, 5f * sy)
                    quadraticTo(3f * sx, 3f * sy, 5f * sx, 3f * sy)
                    lineTo(19f * sx, 3f * sy)
                    quadraticTo(21f * sx, 3f * sy, 21f * sx, 5f * sy)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }

            "plus" -> {
                drawLine(tint, pt(12f, 5f), pt(12f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(5f, 12f), pt(19f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "close" -> {
                drawLine(tint, pt(18f, 6f), pt(6f, 18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(6f, 6f), pt(18f, 18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "back" -> {
                drawLine(tint, pt(19f, 12f), pt(5f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                val head = Path().apply {
                    moveTo(12f * sx, 19f * sy)
                    lineTo(5f * sx, 12f * sy)
                    lineTo(12f * sx, 5f * sy)
                }
                drawPath(head, tint, style = stroke)
            }

            "upload" -> {
                val tray = Path().apply {
                    moveTo(21f * sx, 15f * sy)
                    lineTo(21f * sx, 19f * sy)
                    quadraticTo(21f * sx, 21f * sy, 19f * sx, 21f * sy)
                    lineTo(5f * sx, 21f * sy)
                    quadraticTo(3f * sx, 21f * sy, 3f * sx, 19f * sy)
                    lineTo(3f * sx, 15f * sy)
                }
                drawPath(tray, tint, style = stroke)
                val arrow = Path().apply {
                    moveTo(17f * sx, 8f * sy)
                    lineTo(12f * sx, 3f * sy)
                    lineTo(7f * sx, 8f * sy)
                }
                drawPath(arrow, tint, style = stroke)
                drawLine(tint, pt(12f, 3f), pt(12f, 15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "check" -> {
                val p = Path().apply {
                    moveTo(20f * sx, 6f * sy)
                    lineTo(9f * sx, 17f * sy)
                    lineTo(4f * sx, 12f * sy)
                }
                drawPath(p, tint, style = stroke)
            }

            "bell" -> {
                val bell = Path().apply {
                    moveTo(18f * sx, 8f * sy)
                    cubicTo(18f * sx, 4.7f * sy, 15.3f * sx, 2f * sy, 12f * sx, 2f * sy)
                    cubicTo(8.7f * sx, 2f * sy, 6f * sx, 4.7f * sy, 6f * sx, 8f * sy)
                    cubicTo(6f * sx, 15f * sy, 3f * sx, 17f * sy, 3f * sx, 17f * sy)
                    lineTo(21f * sx, 17f * sy)
                    cubicTo(21f * sx, 17f * sy, 18f * sx, 15f * sy, 18f * sx, 8f * sy)
                }
                drawPath(bell, tint, style = stroke)
                drawLine(tint, pt(10.3f, 21f), pt(13.7f, 21f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "edit" -> {
                val pen = Path().apply {
                    moveTo(12f * sx, 20f * sy)
                    lineTo(21f * sx, 20f * sy)
                    moveTo(16.5f * sx, 3.5f * sy)
                    lineTo(20.5f * sx, 7.5f * sy)
                    lineTo(7f * sx, 21f * sy)
                    lineTo(3f * sx, 21f * sy)
                    lineTo(3f * sx, 17f * sy)
                    close()
                }
                drawPath(pen, tint, style = stroke)
            }

            "megaphone" -> {
                val horn = Path().apply {
                    moveTo(3f * sx, 11f * sy)
                    lineTo(14f * sx, 6f * sy)
                    lineTo(14f * sx, 18f * sy)
                    lineTo(3f * sx, 13f * sy)
                    close()
                }
                drawPath(horn, tint, style = stroke)
                drawLine(tint, pt(14f, 8f), pt(20f, 5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(14f, 16f), pt(20f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(6f, 14f), pt(7.5f, 20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "chart" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(3f, 3f),
                    size = Size(18f * sx, 18f * sy),
                    cornerRadius = CornerRadius(3f * sx, 3f * sy),
                    style = stroke
                )
                drawLine(tint, pt(8f, 17f), pt(8f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(12f, 17f), pt(12f, 8f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(16f, 17f), pt(16f, 14f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "ticket" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(2f, 6f),
                    size = Size(20f * sx, 12f * sy),
                    cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
                    style = stroke
                )
                drawLine(tint, pt(9f, 6f), pt(9f, 18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(13f, 10f), pt(18f, 10f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(13f, 14f), pt(16.5f, 14f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "layers" -> {
                val top = Path().apply {
                    moveTo(12f * sx, 2f * sy)
                    lineTo(22f * sx, 7f * sy)
                    lineTo(12f * sx, 12f * sy)
                    lineTo(2f * sx, 7f * sy)
                    close()
                }
                drawPath(top, tint, style = stroke)
                val mid = Path().apply {
                    moveTo(2f * sx, 12f * sy)
                    lineTo(12f * sx, 17f * sy)
                    lineTo(22f * sx, 12f * sy)
                }
                drawPath(mid, tint, style = stroke)
                val bot = Path().apply {
                    moveTo(2f * sx, 17f * sy)
                    lineTo(12f * sx, 22f * sy)
                    lineTo(22f * sx, 17f * sy)
                }
                drawPath(bot, tint, style = stroke)
            }

            "trophy" -> {
                val cup = Path().apply {
                    moveTo(6f * sx, 4f * sy)
                    lineTo(18f * sx, 4f * sy)
                    lineTo(16f * sx, 13f * sy)
                    quadraticTo(12f * sx, 16f * sy, 8f * sx, 13f * sy)
                    close()
                }
                drawPath(cup, tint, style = stroke)
                drawLine(tint, pt(12f, 15f), pt(12f, 20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(8f, 20f), pt(16f, 20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "radio" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(3f, 8f),
                    size = Size(18f * sx, 12f * sy),
                    cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
                    style = stroke
                )
                drawLine(tint, pt(7f, 8f), pt(17f, 3f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 2.6f * sx, center = pt(8.5f, 14f), style = stroke)
                drawLine(tint, pt(14f, 12f), pt(18f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(14f, 16f), pt(18f, 16f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "wallet" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(3f, 5f),
                    size = Size(18f * sx, 14f * sy),
                    cornerRadius = CornerRadius(3f * sx, 3f * sy),
                    style = stroke
                )
                drawLine(tint, pt(3f, 9f), pt(21f, 9f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 1.4f * sx, center = pt(16.5f, 14f))
            }

            "briefcase" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(3f, 7f),
                    size = Size(18f * sx, 13f * sy),
                    cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = pt(8f, 3f),
                    size = Size(8f * sx, 4f * sy),
                    cornerRadius = CornerRadius(1.2f * sx, 1.2f * sy),
                    style = stroke
                )
            }

            "sparkles" -> {
                val star = Path().apply {
                    moveTo(12f * sx, 2f * sy)
                    lineTo(14.5f * sx, 9.5f * sy)
                    lineTo(22f * sx, 12f * sy)
                    lineTo(14.5f * sx, 14.5f * sy)
                    lineTo(12f * sx, 22f * sy)
                    lineTo(9.5f * sx, 14.5f * sy)
                    lineTo(2f * sx, 12f * sy)
                    lineTo(9.5f * sx, 9.5f * sy)
                    close()
                }
                drawPath(star, tint, style = stroke)
            }

            "send" -> {
                val plane = Path().apply {
                    moveTo(22f * sx, 2f * sy)
                    lineTo(11f * sx, 13f * sy)
                    moveTo(22f * sx, 2f * sy)
                    lineTo(15f * sx, 22f * sy)
                    lineTo(11f * sx, 13f * sy)
                    lineTo(2f * sx, 9f * sy)
                    close()
                }
                drawPath(plane, tint, style = stroke)
            }

            "play" -> {
                val tri = Path().apply {
                    moveTo(6f * sx, 4f * sy)
                    lineTo(20f * sx, 12f * sy)
                    lineTo(6f * sx, 20f * sy)
                    close()
                }
                drawPath(tri, tint, style = stroke)
            }

            "trash" -> {
                drawLine(tint, pt(4f, 6f), pt(20f, 6f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawRoundRect(
                    color = tint,
                    topLeft = pt(6f, 6f),
                    size = Size(12f * sx, 15f * sy),
                    cornerRadius = CornerRadius(2f * sx, 2f * sy),
                    style = stroke
                )
                drawLine(tint, pt(10f, 10f), pt(10f, 17f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(14f, 10f), pt(14f, 17f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "rotate" -> {
                val arc = Path().apply {
                    moveTo(21f * sx, 12f * sy)
                    cubicTo(21f * sx, 7f * sy, 17f * sx, 3f * sy, 12f * sx, 3f * sy)
                    cubicTo(7f * sx, 3f * sy, 3f * sx, 7f * sy, 3f * sx, 12f * sy)
                    cubicTo(3f * sx, 17f * sy, 7f * sx, 21f * sy, 12f * sx, 21f * sy)
                    cubicTo(15.3f * sx, 21f * sy, 18.2f * sx, 19.2f * sy, 19.7f * sx, 16.5f * sy)
                }
                drawPath(arc, tint, style = stroke)
                drawLine(tint, pt(21f, 6f), pt(21f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(15f, 12f), pt(21f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "camera" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(3f, 7f),
                    size = Size(18f * sx, 13f * sy),
                    cornerRadius = CornerRadius(3f * sx, 3f * sy),
                    style = stroke
                )
                drawCircle(tint, radius = 3.5f * sx, center = pt(12f, 13.5f), style = stroke)
                drawLine(tint, pt(8f, 7f), pt(10f, 4f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(10f, 4f), pt(14f, 4f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(14f, 4f), pt(16f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "newspaper" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(3f, 4f),
                    size = Size(18f * sx, 16f * sy),
                    cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
                    style = stroke
                )
                drawLine(tint, pt(7f, 9f), pt(17f, 9f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(7f, 13f), pt(13f, 13f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(7f, 16.5f), pt(11f, 16.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "search" -> {
                drawCircle(tint, radius = 6.8f * sx, center = pt(10.8f, 10.8f), style = stroke)
                drawLine(tint, pt(16f, 16f), pt(21f, 21f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "pause" -> {
                drawRoundRect(tint, topLeft = pt(6f, 4f), size = Size(4f * sx, 16f * sy), cornerRadius = CornerRadius(1.2f * sx, 1.2f * sy), style = stroke)
                drawRoundRect(tint, topLeft = pt(14f, 4f), size = Size(4f * sx, 16f * sy), cornerRadius = CornerRadius(1.2f * sx, 1.2f * sy), style = stroke)
            }

            "heart" -> {
                val heart = Path().apply {
                    moveTo(12f * sx, 20.5f * sy)
                    cubicTo(4f * sx, 15.2f * sy, 2.5f * sx, 10.5f * sy, 5.2f * sx, 7.2f * sy)
                    cubicTo(7.4f * sx, 4.5f * sy, 10.8f * sx, 5.2f * sy, 12f * sx, 8f * sy)
                    cubicTo(13.2f * sx, 5.2f * sy, 16.6f * sx, 4.5f * sy, 18.8f * sx, 7.2f * sy)
                    cubicTo(21.5f * sx, 10.5f * sy, 20f * sx, 15.2f * sy, 12f * sx, 20.5f * sy)
                    close()
                }
                drawPath(heart, tint, style = stroke)
            }

            "heart_fill" -> {
                val heart = Path().apply {
                    moveTo(12f * sx, 20.5f * sy)
                    cubicTo(4f * sx, 15.2f * sy, 2.5f * sx, 10.5f * sy, 5.2f * sx, 7.2f * sy)
                    cubicTo(7.4f * sx, 4.5f * sy, 10.8f * sx, 5.2f * sy, 12f * sx, 8f * sy)
                    cubicTo(13.2f * sx, 5.2f * sy, 16.6f * sx, 4.5f * sy, 18.8f * sx, 7.2f * sy)
                    cubicTo(21.5f * sx, 10.5f * sy, 20f * sx, 15.2f * sy, 12f * sx, 20.5f * sy)
                    close()
                }
                drawPath(heart, tint)
            }

            "bookmark" -> {
                val bm = Path().apply {
                    moveTo(6f * sx, 3f * sy)
                    lineTo(18f * sx, 3f * sy)
                    lineTo(18f * sx, 21f * sy)
                    lineTo(12f * sx, 16.8f * sy)
                    lineTo(6f * sx, 21f * sy)
                    close()
                }
                drawPath(bm, tint, style = stroke)
            }

            "bookmark_fill" -> {
                val bm = Path().apply {
                    moveTo(6f * sx, 3f * sy)
                    lineTo(18f * sx, 3f * sy)
                    lineTo(18f * sx, 21f * sy)
                    lineTo(12f * sx, 16.8f * sy)
                    lineTo(6f * sx, 21f * sy)
                    close()
                }
                drawPath(bm, tint)
            }

            "share" -> {
                drawCircle(tint, radius = 2.6f * sx, center = pt(18f, 5.5f), style = stroke)
                drawCircle(tint, radius = 2.6f * sx, center = pt(6f, 12f), style = stroke)
                drawCircle(tint, radius = 2.6f * sx, center = pt(18f, 18.5f), style = stroke)
                drawLine(tint, pt(8.4f, 10.8f), pt(15.6f, 6.7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(8.4f, 13.2f), pt(15.6f, 17.3f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "shuffle" -> {
                val p1 = Path().apply {
                    moveTo(3f * sx, 17f * sy)
                    lineTo(7f * sx, 17f * sy)
                    lineTo(17f * sx, 7f * sy)
                    lineTo(21f * sx, 7f * sy)
                }
                val p2 = Path().apply {
                    moveTo(3f * sx, 7f * sy)
                    lineTo(7f * sx, 7f * sy)
                    lineTo(17f * sx, 17f * sy)
                    lineTo(21f * sx, 17f * sy)
                }
                drawPath(p1, tint, style = stroke)
                drawPath(p2, tint, style = stroke)
                drawLine(tint, pt(18.5f, 4.5f), pt(21f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(18.5f, 19.5f), pt(21f, 17f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "repeat" -> {
                drawLine(tint, pt(5f, 7f), pt(19f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(16f, 4f), pt(19f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(16f, 10f), pt(19f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(19f, 17f), pt(5f, 17f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(8f, 14f), pt(5f, 17f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(8f, 20f), pt(5f, 17f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "skip_next" -> {
                val tri = Path().apply {
                    moveTo(5f * sx, 5f * sy)
                    lineTo(15f * sx, 12f * sy)
                    lineTo(5f * sx, 19f * sy)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, pt(18.5f, 5f), pt(18.5f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "skip_prev" -> {
                val tri = Path().apply {
                    moveTo(19f * sx, 5f * sy)
                    lineTo(9f * sx, 12f * sy)
                    lineTo(19f * sx, 19f * sy)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, pt(5.5f, 5f), pt(5.5f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "globe" -> {
                drawCircle(tint, radius = 9f * sx, center = pt(12f, 12f), style = stroke)
                drawLine(tint, pt(3f, 12f), pt(21f, 12f), strokeWidth = stroke.width * 0.85f)
                drawOval(tint, topLeft = pt(8f, 3f), size = Size(8f * sx, 18f * sy), style = stroke)
            }

            "building" -> {
                drawRoundRect(tint, topLeft = pt(5f, 3f), size = Size(14f * sx, 18f * sy), cornerRadius = CornerRadius(1.8f * sx, 1.8f * sy), style = stroke)
                drawLine(tint, pt(9f, 8f), pt(10.5f, 8f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(13.5f, 8f), pt(15f, 8f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(9f, 12f), pt(10.5f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(13.5f, 12f), pt(15f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(10.5f, 21f), pt(10.5f, 16.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(13.5f, 21f), pt(13.5f, 16.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "sliders" -> {
                drawLine(tint, pt(4f, 6f), pt(20f, 6f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(4f, 12f), pt(20f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(4f, 18f), pt(20f, 18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 2.1f * sx, center = pt(9f, 6f), style = stroke)
                drawCircle(tint, radius = 2.1f * sx, center = pt(15f, 12f), style = stroke)
                drawCircle(tint, radius = 2.1f * sx, center = pt(8f, 18f), style = stroke)
            }

            "wifi" -> {
                val a1 = Path().apply { moveTo(3f * sx, 9.5f * sy); quadraticTo(12f * sx, 2.5f * sy, 21f * sx, 9.5f * sy) }
                val a2 = Path().apply { moveTo(6.5f * sx, 13.5f * sy); quadraticTo(12f * sx, 8.8f * sy, 17.5f * sx, 13.5f * sy) }
                drawPath(a1, tint, style = stroke)
                drawPath(a2, tint, style = stroke)
                drawCircle(tint, radius = 1.6f * sx, center = pt(12f, 18f))
            }

            "lock" -> {
                drawRoundRect(tint, topLeft = pt(5f, 10f), size = Size(14f * sx, 11f * sy), cornerRadius = CornerRadius(2.2f * sx, 2.2f * sy), style = stroke)
                val shackle = Path().apply {
                    moveTo(8f * sx, 10f * sy)
                    lineTo(8f * sx, 7f * sy)
                    cubicTo(8f * sx, 4.2f * sy, 16f * sx, 4.2f * sy, 16f * sx, 7f * sy)
                    lineTo(16f * sx, 10f * sy)
                }
                drawPath(shackle, tint, style = stroke)
            }

            "music" -> {
                drawLine(tint, pt(9f, 18f), pt(9f, 6f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(19f, 16f), pt(19f, 4f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(9f, 6f), pt(19f, 4f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 2.6f * sx, center = pt(6.5f, 18f), style = stroke)
                drawCircle(tint, radius = 2.6f * sx, center = pt(16.5f, 16f), style = stroke)
            }

            "film" -> {
                drawRoundRect(tint, topLeft = pt(3f, 5f), size = Size(18f * sx, 14f * sy), cornerRadius = CornerRadius(2f * sx, 2f * sy), style = stroke)
                drawLine(tint, pt(7f, 5f), pt(7f, 19f), strokeWidth = stroke.width * 0.85f)
                drawLine(tint, pt(17f, 5f), pt(17f, 19f), strokeWidth = stroke.width * 0.85f)
                drawLine(tint, pt(3f, 12f), pt(21f, 12f), strokeWidth = stroke.width * 0.85f)
            }

            "calendar" -> {
                drawRoundRect(tint, topLeft = pt(3f, 5f), size = Size(18f * sx, 16f * sy), cornerRadius = CornerRadius(2.4f * sx, 2.4f * sy), style = stroke)
                drawLine(tint, pt(3f, 10f), pt(21f, 10f), strokeWidth = stroke.width)
                drawLine(tint, pt(8f, 3f), pt(8f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(16f, 3f), pt(16f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "map_pin" -> {
                val pin = Path().apply {
                    moveTo(12f * sx, 21f * sy)
                    cubicTo(6f * sx, 15.5f * sy, 5f * sx, 11.2f * sy, 5f * sx, 9f * sy)
                    cubicTo(5f * sx, 5.1f * sy, 8.1f * sx, 2.5f * sy, 12f * sx, 2.5f * sy)
                    cubicTo(15.9f * sx, 2.5f * sy, 19f * sx, 5.1f * sy, 19f * sx, 9f * sy)
                    cubicTo(19f * sx, 11.2f * sy, 18f * sx, 15.5f * sy, 12f * sx, 21f * sy)
                    close()
                }
                drawPath(pin, tint, style = stroke)
                drawCircle(tint, radius = 2.4f * sx, center = pt(12f, 9f), style = stroke)
            }

            "user" -> {
                drawCircle(tint, radius = 4f * sx, center = pt(12f, 8f), style = stroke)
                val body = Path().apply {
                    moveTo(5f * sx, 20f * sy)
                    cubicTo(5f * sx, 15.5f * sy, 8f * sx, 14f * sy, 12f * sx, 14f * sy)
                    cubicTo(16f * sx, 14f * sy, 19f * sx, 15.5f * sy, 19f * sx, 20f * sy)
                }
                drawPath(body, tint, style = stroke)
            }

            "users" -> {
                drawCircle(tint, radius = 3.2f * sx, center = pt(9f, 8.5f), style = stroke)
                drawCircle(tint, radius = 2.6f * sx, center = pt(16.5f, 9.5f), style = stroke)
                val b1 = Path().apply {
                    moveTo(3f * sx, 20f * sy)
                    cubicTo(3f * sx, 15.8f * sy, 5.8f * sx, 14f * sy, 9f * sx, 14f * sy)
                    cubicTo(12.2f * sx, 14f * sy, 15f * sx, 15.8f * sy, 15f * sx, 20f * sy)
                }
                val b2 = Path().apply {
                    moveTo(15.2f * sx, 14.5f * sy)
                    cubicTo(18f * sx, 14.5f * sy, 20.5f * sx, 16f * sy, 20.5f * sx, 19.5f * sy)
                }
                drawPath(b1, tint, style = stroke)
                drawPath(b2, tint, style = stroke)
            }

            "trending" -> {
                val line = Path().apply {
                    moveTo(3f * sx, 17f * sy)
                    lineTo(9.5f * sx, 10.5f * sy)
                    lineTo(13.5f * sx, 14.5f * sy)
                    lineTo(21f * sx, 7f * sy)
                }
                drawPath(line, tint, style = stroke)
                drawLine(tint, pt(15.5f, 7f), pt(21f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(21f, 12.5f), pt(21f, 7f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "shield" -> {
                val sh = Path().apply {
                    moveTo(12f * sx, 2.5f * sy)
                    lineTo(20f * sx, 6f * sy)
                    lineTo(20f * sx, 12f * sy)
                    cubicTo(20f * sx, 17f * sy, 16.2f * sx, 20f * sy, 12f * sx, 21.8f * sy)
                    cubicTo(7.8f * sx, 20f * sy, 4f * sx, 17f * sy, 4f * sx, 12f * sy)
                    lineTo(4f * sx, 6f * sy)
                    close()
                }
                drawPath(sh, tint, style = stroke)
            }

            "arrow_up" -> {
                drawLine(tint, pt(12f, 19f), pt(12f, 5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(6.5f, 10.5f), pt(12f, 5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(17.5f, 10.5f), pt(12f, 5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "arrow_down" -> {
                drawLine(tint, pt(12f, 5f), pt(12f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(6.5f, 13.5f), pt(12f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(17.5f, 13.5f), pt(12f, 19f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "star" -> {
                val st = Path().apply {
                    moveTo(12f * sx, 2.6f * sy)
                    lineTo(14.9f * sx, 8.6f * sy)
                    lineTo(21.4f * sx, 9.5f * sy)
                    lineTo(16.7f * sx, 14f * sy)
                    lineTo(17.8f * sx, 20.5f * sy)
                    lineTo(12f * sx, 17.4f * sy)
                    lineTo(6.2f * sx, 20.5f * sy)
                    lineTo(7.3f * sx, 14f * sy)
                    lineTo(2.6f * sx, 9.5f * sy)
                    lineTo(9.1f * sx, 8.6f * sy)
                    close()
                }
                drawPath(st, tint, style = stroke)
            }

            "dollar" -> {
                drawLine(tint, pt(12f, 3f), pt(12f, 21f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                val sPath = Path().apply {
                    moveTo(16.5f * sx, 7.5f * sy)
                    cubicTo(16.5f * sx, 5.2f * sy, 7.5f * sx, 5.2f * sy, 7.5f * sx, 8.8f * sy)
                    cubicTo(7.5f * sx, 12.2f * sy, 16.5f * sx, 11.8f * sy, 16.5f * sx, 15.2f * sy)
                    cubicTo(16.5f * sx, 18.8f * sy, 7.5f * sx, 18.8f * sy, 7.5f * sx, 16.5f * sy)
                }
                drawPath(sPath, tint, style = stroke)
            }

            "flash" -> {
                val bolt = Path().apply {
                    moveTo(13f * sx, 2f * sy)
                    lineTo(4.5f * sx, 13f * sy)
                    lineTo(11.5f * sx, 13f * sy)
                    lineTo(10.5f * sx, 22f * sy)
                    lineTo(19.5f * sx, 10.5f * sy)
                    lineTo(12.5f * sx, 10.5f * sy)
                    close()
                }
                drawPath(bolt, tint, style = stroke)
            }

            "flip_camera" -> {
                val topArc = Path().apply {
                    moveTo(4f * sx, 10f * sy)
                    cubicTo(6f * sx, 4.5f * sy, 14f * sx, 3.5f * sy, 18.5f * sx, 8f * sy)
                }
                drawPath(topArc, tint, style = stroke)
                drawLine(tint, pt(18.5f, 8f), pt(18.5f, 4.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(18.5f, 8f), pt(15f, 8f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                val botArc = Path().apply {
                    moveTo(20f * sx, 14f * sy)
                    cubicTo(18f * sx, 19.5f * sy, 10f * sx, 20.5f * sy, 5.5f * sx, 16f * sy)
                }
                drawPath(botArc, tint, style = stroke)
                drawLine(tint, pt(5.5f, 16f), pt(5.5f, 19.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(5.5f, 16f), pt(9f, 16f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "cube" -> {
                val cube = Path().apply {
                    moveTo(12f * sx, 2.5f * sy)
                    lineTo(20.5f * sx, 7.2f * sy)
                    lineTo(20.5f * sx, 16.8f * sy)
                    lineTo(12f * sx, 21.5f * sy)
                    lineTo(3.5f * sx, 16.8f * sy)
                    lineTo(3.5f * sx, 7.2f * sy)
                    close()
                }
                drawPath(cube, tint, style = stroke)
                drawLine(tint, pt(3.5f, 7.2f), pt(12f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(20.5f, 7.2f), pt(12f, 12f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(12f, 12f), pt(12f, 21.5f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "video" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(2.5f, 6f),
                    size = Size(13f * sx, 12f * sy),
                    cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
                    style = stroke
                )
                val lens = Path().apply {
                    moveTo(15.5f * sx, 10f * sy)
                    lineTo(21.5f * sx, 6.8f * sy)
                    lineTo(21.5f * sx, 17.2f * sy)
                    lineTo(15.5f * sx, 14f * sy)
                    close()
                }
                drawPath(lens, tint, style = stroke)
            }

            "phone" -> {
                val receiver = Path().apply {
                    moveTo(5.5f * sx, 4f * sy)
                    lineTo(9f * sx, 4f * sy)
                    lineTo(10.6f * sx, 8.2f * sy)
                    lineTo(8.3f * sx, 9.8f * sy)
                    cubicTo(9.6f * sx, 12.6f * sy, 11.4f * sx, 14.4f * sy, 14.2f * sx, 15.7f * sy)
                    lineTo(15.8f * sx, 13.4f * sy)
                    lineTo(20f * sx, 15f * sy)
                    lineTo(20f * sx, 18.5f * sy)
                    cubicTo(20f * sx, 19.8f * sy, 18.9f * sx, 20.8f * sy, 17.5f * sx, 20.6f * sy)
                    cubicTo(9.8f * sx, 19.7f * sy, 4.3f * sx, 14.2f * sy, 3.4f * sx, 6.5f * sy)
                    cubicTo(3.2f * sx, 5.1f * sy, 4.2f * sx, 4f * sy, 5.5f * sx, 4f * sy)
                    close()
                }
                drawPath(receiver, tint, style = stroke)
            }

            "volume_on" -> {
                val speaker = Path().apply {
                    moveTo(3f * sx, 9.5f * sy)
                    lineTo(7f * sx, 9.5f * sy)
                    lineTo(12f * sx, 5f * sy)
                    lineTo(12f * sx, 19f * sy)
                    lineTo(7f * sx, 14.5f * sy)
                    lineTo(3f * sx, 14.5f * sy)
                    close()
                }
                drawPath(speaker, tint, style = stroke)
                val w1 = Path().apply {
                    moveTo(15.5f * sx, 8.8f * sy)
                    quadraticTo(17.8f * sx, 12f * sy, 15.5f * sx, 15.2f * sy)
                }
                val w2 = Path().apply {
                    moveTo(18.5f * sx, 6f * sy)
                    quadraticTo(22f * sx, 12f * sy, 18.5f * sx, 18f * sy)
                }
                drawPath(w1, tint, style = stroke)
                drawPath(w2, tint, style = stroke)
            }

            "volume_off" -> {
                val speaker = Path().apply {
                    moveTo(3f * sx, 9.5f * sy)
                    lineTo(7f * sx, 9.5f * sy)
                    lineTo(12f * sx, 5f * sy)
                    lineTo(12f * sx, 19f * sy)
                    lineTo(7f * sx, 14.5f * sy)
                    lineTo(3f * sx, 14.5f * sy)
                    close()
                }
                drawPath(speaker, tint, style = stroke)
                drawLine(tint, pt(16f, 9f), pt(21f, 15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(21f, 9f), pt(16f, 15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "copy" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(9f, 9f),
                    size = Size(12f * sx, 12f * sy),
                    cornerRadius = CornerRadius(2f * sx, 2f * sy),
                    style = stroke
                )
                val back = Path().apply {
                    moveTo(5f * sx, 15f * sy)
                    lineTo(4f * sx, 15f * sy)
                    quadraticTo(3f * sx, 15f * sy, 3f * sx, 14f * sy)
                    lineTo(3f * sx, 4f * sy)
                    quadraticTo(3f * sx, 3f * sy, 4f * sx, 3f * sy)
                    lineTo(14f * sx, 3f * sy)
                    quadraticTo(15f * sx, 3f * sy, 15f * sx, 4f * sy)
                    lineTo(15f * sx, 5f * sy)
                }
                drawPath(back, tint, style = stroke)
            }

            "double_check" -> {
                val p1 = Path().apply {
                    moveTo(2.5f * sx, 13f * sy)
                    lineTo(6.5f * sx, 17f * sy)
                    lineTo(14.5f * sx, 7.5f * sy)
                }
                val p2 = Path().apply {
                    moveTo(8.5f * sx, 13.5f * sy)
                    lineTo(12f * sx, 17f * sy)
                    lineTo(21f * sx, 7.5f * sy)
                }
                drawPath(p1, tint, style = stroke)
                drawPath(p2, tint, style = stroke)
            }

            "verified" -> {
                drawCircle(tint, radius = 9.5f * sx, center = pt(12f, 12f))
                val tick = Path().apply {
                    moveTo(7.5f * sx, 12.2f * sy)
                    lineTo(10.6f * sx, 15.3f * sy)
                    lineTo(16.6f * sx, 8.8f * sy)
                }
                drawPath(
                    tick,
                    Color.White,
                    style = Stroke(width = 2.4f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            "grid" -> {
                drawRoundRect(tint, topLeft = pt(3f, 3f), size = Size(18f * sx, 18f * sy), cornerRadius = CornerRadius(2f * sx, 2f * sy), style = stroke)
                drawLine(tint, pt(9f, 3f), pt(9f, 21f), strokeWidth = stroke.width * 0.85f)
                drawLine(tint, pt(15f, 3f), pt(15f, 21f), strokeWidth = stroke.width * 0.85f)
                drawLine(tint, pt(3f, 9f), pt(21f, 9f), strokeWidth = stroke.width * 0.85f)
                drawLine(tint, pt(3f, 15f), pt(21f, 15f), strokeWidth = stroke.width * 0.85f)
            }

            "more_horiz" -> {
                drawCircle(tint, radius = 1.6f * sx, center = pt(5.5f, 12f))
                drawCircle(tint, radius = 1.6f * sx, center = pt(12f, 12f))
                drawCircle(tint, radius = 1.6f * sx, center = pt(18.5f, 12f))
            }

            "hash" -> {
                drawLine(tint, pt(4f, 9f), pt(20f, 9f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(4f, 15f), pt(20f, 15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(10f, 3f), pt(8f, 21f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, pt(16f, 3f), pt(14f, 21f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "unlock" -> {
                drawRoundRect(tint, topLeft = pt(5f, 10f), size = Size(14f * sx, 11f * sy), cornerRadius = CornerRadius(2.2f * sx, 2.2f * sy), style = stroke)
                val shackle = Path().apply {
                    moveTo(8f * sx, 10f * sy)
                    lineTo(8f * sx, 7f * sy)
                    cubicTo(8f * sx, 4.2f * sy, 15.6f * sx, 4.2f * sy, 15.8f * sx, 6.8f * sy)
                }
                drawPath(shackle, tint, style = stroke)
            }

            "eye" -> {
                val eyePath = Path().apply {
                    moveTo(2f * sx, 12f * sy)
                    cubicTo(5.5f * sx, 5.5f * sy, 18.5f * sx, 5.5f * sy, 22f * sx, 12f * sy)
                    cubicTo(18.5f * sx, 18.5f * sy, 5.5f * sx, 18.5f * sy, 2f * sx, 12f * sy)
                    close()
                }
                drawPath(eyePath, tint, style = stroke)
                drawCircle(tint, radius = 3f * sx, center = pt(12f, 12f), style = stroke)
            }

            "eye_off" -> {
                val topArc = Path().apply {
                    moveTo(3f * sx, 12f * sy)
                    cubicTo(6.5f * sx, 6f * sy, 17.5f * sx, 6f * sy, 21f * sx, 12f * sy)
                }
                val botArc = Path().apply {
                    moveTo(3f * sx, 12f * sy)
                    cubicTo(6.5f * sx, 18f * sy, 17.5f * sx, 18f * sy, 21f * sx, 12f * sy)
                }
                drawPath(topArc, tint, style = stroke)
                drawPath(botArc, tint, style = stroke)
                drawLine(tint, pt(4f, 4f), pt(20f, 20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "undo" -> {
                val arc = Path().apply {
                    moveTo(4f * sx, 9f * sy)
                    lineTo(14.5f * sx, 9f * sy)
                    cubicTo(18.5f * sx, 9f * sy, 20.5f * sx, 11.5f * sy, 20.5f * sx, 14.5f * sy)
                    cubicTo(20.5f * sx, 17.5f * sy, 18.5f * sx, 19.5f * sy, 14.5f * sx, 19.5f * sy)
                    lineTo(9f * sx, 19.5f * sy)
                }
                drawPath(arc, tint, style = stroke)
                val arrow = Path().apply {
                    moveTo(8f * sx, 5f * sy)
                    lineTo(4f * sx, 9f * sy)
                    lineTo(8f * sx, 13f * sy)
                }
                drawPath(arrow, tint, style = stroke)
            }

            "redo" -> {
                val arc = Path().apply {
                    moveTo(20f * sx, 9f * sy)
                    lineTo(9.5f * sx, 9f * sy)
                    cubicTo(5.5f * sx, 9f * sy, 3.5f * sx, 11.5f * sy, 3.5f * sx, 14.5f * sy)
                    cubicTo(3.5f * sx, 17.5f * sy, 5.5f * sx, 19.5f * sy, 9.5f * sx, 19.5f * sy)
                    lineTo(15f * sx, 19.5f * sy)
                }
                drawPath(arc, tint, style = stroke)
                val arrow = Path().apply {
                    moveTo(16f * sx, 5f * sy)
                    lineTo(20f * sx, 9f * sy)
                    lineTo(16f * sx, 13f * sy)
                }
                drawPath(arrow, tint, style = stroke)
            }

            "save" -> {
                val body = Path().apply {
                    moveTo(4f * sx, 4f * sy)
                    lineTo(17f * sx, 4f * sy)
                    lineTo(20f * sx, 7f * sy)
                    lineTo(20f * sx, 20f * sy)
                    lineTo(4f * sx, 20f * sy)
                    close()
                }
                drawPath(body, tint, style = stroke)
                drawRoundRect(tint, topLeft = pt(7f, 4f), size = Size(8f * sx, 5f * sy), cornerRadius = CornerRadius(1f * sx, 1f * sy), style = stroke)
                drawRoundRect(tint, topLeft = pt(7f, 13f), size = Size(10f * sx, 7f * sy), cornerRadius = CornerRadius(1.2f * sx, 1.2f * sy), style = stroke)
            }
        }
    }
}

