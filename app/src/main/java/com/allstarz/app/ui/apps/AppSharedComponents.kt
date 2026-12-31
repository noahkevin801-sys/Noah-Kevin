package com.allstarz.app.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon

data class AppTabItem(val id: String, val label: String, val icon: String)

/**
 * Shared full-screen native scaffold for every internal app in All Starz 2.1.3.
 * Respects status bar, navigation bar, IME/keyboard insets, and all 8 themes.
 */
@Composable
fun StarzAppChrome(
    title: String,
    subtitle: String = "",
    accentColor: Color,
    isOnline: Boolean = false,
    onBack: () -> Unit,
    tabs: List<AppTabItem> = emptyList(),
    activeTabId: String = "",
    onSelectTab: (String) -> Unit = {},
    headerAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = LocalStarzPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgPage)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassCard(
                modifier = Modifier.size(40.dp),
                cornerRadius = 999.dp,
                onClick = onBack,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    StarzIcon("back", p.textPrimary, size = 18.dp, strokeWidthDp = 2.2f)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = p.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = p.textMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (headerAction != null) {
                headerAction()
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSubtleBg)
                        .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) p.accentEmerald else p.textMuted)
                    )
                    Text(
                        text = if (isOnline) "Synchro" else "Local",
                        color = p.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Subtle accent divider
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(accentColor.copy(alpha = 0.28f))
        )

        // Main screen body
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            content()
        }

        // Native internal bottom tab bar
        if (tabs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(p.glassSubtleBg)
                    .border(1.dp, p.glassBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val active = tab.id == activeTabId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (active) accentColor.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { onSelectTab(tab.id) }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StarzIcon(
                            name = tab.icon,
                            tint = if (active) accentColor else p.textMuted,
                            size = 18.dp,
                            strokeWidthDp = if (active) 2.2f else 1.8f
                        )
                        Text(
                            text = tab.label,
                            color = if (active) p.textPrimary else p.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StarzIcon("search", p.textMuted, size = 16.dp, strokeWidthDp = 2.1f)
            Box(modifier = Modifier.weight(1f)) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(p.accentPrimary),
                    decorationBox = { inner ->
                        if (value.isEmpty()) Text(placeholder, color = p.textMuted, fontSize = 12.5.sp)
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                StarzIcon(
                    "close",
                    p.textMuted,
                    size = 14.dp,
                    modifier = Modifier.clickable { onValueChange("") }
                )
            }
        }
    }
}

@Composable
fun StarzBarChart(
    values: List<Float>,
    labels: List<String>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val maxVal = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(10f, 36f)
            values.forEachIndexed { idx, v ->
                val ratio = (v / maxVal).coerceIn(0.06f, 1f)
                val barH = ratio * (size.height - 14f)
                val x = idx * slotW + (slotW - barW) / 2f
                val y = size.height - barH
                drawRoundRect(
                    color = barColor.copy(alpha = 0.88f),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEach { lbl ->
                Text(lbl, color = p.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
fun StarzLineChart(
    values: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        if (values.size < 2) return@Canvas
        val maxVal = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val minVal = values.minOrNull() ?: 0f
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val norm = (v - minVal) / range
            val y = size.height - 10f - (norm * (size.height - 20f))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(lineColor, radius = 4.5f, center = Offset(x, y))
        }
        drawPath(path, lineColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}

@Composable
fun StarzEmptyState(
    icon: String,
    title: String,
    subtitle: String,
    accent: Color
) {
    val p = LocalStarzPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 30.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            StarzIcon(icon, accent, size = 24.dp, strokeWidthDp = 2f)
        }
        Text(title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, color = p.textMuted, fontSize = 12.sp)
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    color: Color,
    sizeDp: Int = 40
) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "AS" }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.28f))
            .border(1.2.dp, color.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = Color.White, fontSize = (sizeDp * 0.34f).sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun MetricPill(label: String, value: String, valueColor: Color? = null, modifier: Modifier = Modifier) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, color = valueColor ?: p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = p.textMuted, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
fun StarzVerifiedBadge(
    tint: Color = Color(0xFF1D9BF0),
    sizeDp: Int = 14,
    modifier: Modifier = Modifier
) {
    StarzIcon(
        name = "verified",
        tint = tint,
        size = sizeDp.dp,
        modifier = modifier
    )
}

