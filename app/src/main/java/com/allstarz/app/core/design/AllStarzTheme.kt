package com.allstarz.app.core.design

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalStarzPalette = staticCompositionLocalOf {
    ThemeTokenRegistry.resolve(
        colorTheme = AllStarzColorTheme.ROYAL_PURPLE,
        darkMode = true,
        uiStyle = AllStarzUiStyle.LIQUID_GLASS
    )
}

private val StarzTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.15).sp),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun AllStarzTheme(
    colorTheme: AllStarzColorTheme = AllStarzColorTheme.ROYAL_PURPLE,
    darkMode: Boolean = true,
    uiStyle: AllStarzUiStyle = AllStarzUiStyle.LIQUID_GLASS,
    content: @Composable () -> Unit
) {
    val palette = ThemeTokenRegistry.resolve(colorTheme, darkMode, uiStyle)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accentPrimary,
            onPrimary = Color.White,
            secondary = palette.accentSky,
            tertiary = palette.accentEmerald,
            background = palette.bgPage,
            onBackground = palette.textPrimary,
            surface = palette.glassBgMid,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.glassSubtleBg,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder,
            error = palette.accentRose
        )
    } else {
        lightColorScheme(
            primary = palette.accentPrimary,
            onPrimary = Color.White,
            secondary = palette.accentSky,
            tertiary = palette.accentEmerald,
            background = palette.bgPage,
            onBackground = palette.textPrimary,
            surface = palette.glassBgMid,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.glassSubtleBg,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder,
            error = palette.accentRose
        )
    }

    CompositionLocalProvider(LocalStarzPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StarzTypography,
            content = content
        )
    }
}

/**
 * Exact GPU-smooth port of `.liquid-bg` (3 animated floating radial orbs)
 * and `html[data-ui-style="dark_premium"] body` top electric radial glow.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalStarzPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgPage)
    ) {
        if (p.isDarkPremium) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x2E1D4ED8),
                            Color(0x5C0A1124),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, -size.height * 0.06f),
                        radius = size.width * 0.95f
                    )
                )
            }
        } else {
            val infinite = rememberInfiniteTransition(label = "liquid_orbs")
            val floatA by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12_000, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "orb_a"
            )
            val floatB by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 14_000, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "orb_b"
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val orbAR = w * 0.68f
                val orbACenter = Offset(
                    x = -w * 0.06f + floatA * (w * 0.08f),
                    y = h * 0.02f + floatA * (h * 0.06f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to p.orbA,
                        0.40f to p.orbA.copy(alpha = p.orbA.alpha * 0.44f),
                        0.72f to p.orbA.copy(alpha = p.orbA.alpha * 0.14f),
                        1f to Color.Transparent,
                        center = orbACenter,
                        radius = orbAR
                    ),
                    radius = orbAR,
                    center = orbACenter
                )

                val orbBR = w * 0.64f
                val orbBCenter = Offset(
                    x = w * 1.02f - floatB * (w * 0.09f),
                    y = h * 0.96f - floatB * (h * 0.06f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to p.orbB,
                        0.42f to p.orbB.copy(alpha = p.orbB.alpha * 0.44f),
                        0.74f to p.orbB.copy(alpha = p.orbB.alpha * 0.14f),
                        1f to Color.Transparent,
                        center = orbBCenter,
                        radius = orbBR
                    ),
                    radius = orbBR,
                    center = orbBCenter
                )

                val orbCR = w * 0.52f
                val orbCCenter = Offset(
                    x = w * 0.52f - floatA * (w * 0.06f),
                    y = h * 0.48f - floatA * (h * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to p.orbC,
                        0.40f to p.orbC.copy(alpha = p.orbC.alpha * 0.40f),
                        0.72f to p.orbC.copy(alpha = p.orbC.alpha * 0.12f),
                        1f to Color.Transparent,
                        center = orbCCenter,
                        radius = orbCR
                    ),
                    radius = orbCR,
                    center = orbCCenter
                )
            }
        }
        content()
    }
}

/**
 * Exact Kotlin Compose port of `.glass` (Liquid Glass card with specular top sheen,
 * luminous edge border, soft drop shadow, and optional `.glass-live-shimmer` pass).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shimmer: Boolean = false,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalStarzPalette.current
    val effectiveRadius = if (p.isDarkPremium && cornerRadius > 20.dp && cornerRadius < 900.dp) 20.dp else cornerRadius
    val shape = RoundedCornerShape(effectiveRadius)
    val borderColor = if (highlighted) p.accentPrimary.copy(alpha = 0.72f) else p.glassBorder
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.968f else 1f,
        animationSpec = tween(140),
        label = "glass_press_scale"
    )

    val shimmerProgress = if (shimmer && !p.isDarkPremium) {
        val infinite = rememberInfiniteTransition(label = "glass_shimmer")
        infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        ).value
    } else {
        -10f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (p.isDark) 12.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (p.isDark) 0.55f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (p.isDark) 0.65f else 0.16f)
            )
            .clip(shape)
            .background(p.glassBrush)
            .drawBehind {
                if (!p.isDarkPremium) {
                    // Top specular sheen matching .glass::before
                    drawRect(brush = p.glassSheenBrush)
                    // Inner top crisp highlight line (inset 0 1px 0)
                    drawLine(
                        color = if (p.isDark) Color(0x47FFFFFF) else Color(0xF2FFFFFF),
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = 2f
                    )
                }
            }
            .drawWithContent {
                drawContent()
                if (shimmer && !p.isDarkPremium && shimmerProgress in -0.55f..1.55f) {
                    val bandW = size.width * 0.45f
                    val startX = shimmerProgress * size.width
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.13f),
                                Color.Transparent
                            ),
                            startX = startX,
                            endX = startX + bandW
                        )
                    )
                }
            }
            .border(width = if (highlighted) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Exact Kotlin port of `.glass-subtle` (18dp rounded inner rows, cards, feed items).
 */
@Composable
fun LiquidGlassSubtleCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    priority: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalStarzPalette.current
    val shape = RoundedCornerShape(if (p.isDarkPremium && cornerRadius > 15.dp && cornerRadius < 900.dp) 15.dp else cornerRadius)
    val bg = if (priority) p.accentPrimary.copy(alpha = 0.14f) else p.glassSubtleBg
    val borderColor = if (priority) p.accentPrimary.copy(alpha = 0.44f) else p.glassSubtleBorder

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Exact Kotlin port of `.day-week-btn` (Jour / Semaine / Mois Liquid Glass accent pill).
 */
@Composable
fun DayWeekMonthPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 48.dp,
    minWidth: Dp = 68.dp,
    fontSizeSp: Float = 14f,
    horizontalPadding: Dp = 14.dp
) {
    val p = LocalStarzPalette.current
    val shape = RoundedCornerShape(999.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = tween(120),
        label = "dwm_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .widthIn(min = minWidth)
            .height(minHeight)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = p.themeGlow,
                spotColor = p.themeGlow
            )
            .clip(shape)
            .background(p.dayWeekButtonBrush)
            .drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(size.width * 0.15f, 1.5f),
                    end = Offset(size.width * 0.85f, 1.5f),
                    strokeWidth = 2f
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Exact Kotlin port of `.accueil-stat-track` + `.accueil-stat-fill` with `.accueil-stat-fill::after` gleam pass.
 */
@Composable
fun LiquidGlassStatBar(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val targetFraction = (percent.coerceIn(0, 100) / 100f).coerceAtLeast(0.04f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360),
        label = "stat_fill"
    )

    val gleamX = if (!p.isDarkPremium) {
        val infinite = rememberInfiniteTransition(label = "bar_gleam")
        infinite.animateFloat(
            initialValue = -1.0f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5_500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gleam_offset"
        ).value
    } else -5f

    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(12.dp)
            .clip(shape)
            .background(p.statTrackBg)
            .border(1.dp, p.statTrackBorder, shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedFraction)
                .clip(shape)
                .background(p.barGradient)
                .drawBehind {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.42f),
                        topLeft = Offset(0f, 0f),
                        size = size.copy(height = 2.5f),
                        cornerRadius = CornerRadius(999f, 999f)
                    )
                    if (!p.isDarkPremium && gleamX in -0.8f..1.3f) {
                        val bw = size.width * 0.55f
                        val sx = gleamX * size.width
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent),
                                startX = sx,
                                endX = sx + bw
                            )
                        )
                    }
                }
        )
    }
}

@Composable
fun StarzSelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) p.accentPrimary else p.glassSubtleBg)
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.48f) else p.glassSubtleBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else p.textPrimary,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}
