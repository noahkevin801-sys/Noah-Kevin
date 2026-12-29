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
        }
    }
}
