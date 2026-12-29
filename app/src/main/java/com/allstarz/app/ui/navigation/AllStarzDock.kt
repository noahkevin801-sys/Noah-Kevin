package com.allstarz.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.ui.lot1.Lot1NotificationBadges

enum class AllStarzRoute(val route: String, val iconName: String, val label: String) {
    ACCUEIL("accueil", "home", "Accueil"),
    MUSIC("music", "mic", "Studio"),
    CHARTS("charts", "bar", "Charts"),
    APPS("apps", "smartphone", "Apps"),
    SETTINGS("settings", "settings", "Paramètres"),
    CHAT("chat", "chat", "Chat")
}

val DOCK_MAIN_TABS = listOf(
    AllStarzRoute.ACCUEIL,
    AllStarzRoute.MUSIC,
    AllStarzRoute.CHARTS,
    AllStarzRoute.APPS,
    AllStarzRoute.SETTINGS
)

/**
 * Mirrors `shouldHideGlobalNav` from `script.js` so nested studio editors / immersive apps
 * automatically hide the floating bottom dock once implemented in Lots 3-5.
 */
fun shouldHideGlobalNav(
    route: String,
    activeStudioEditorOpen: Boolean = false,
    activeImmersiveApp: Boolean = false
): Boolean {
    if (activeStudioEditorOpen || activeImmersiveApp) return true
    return route.startsWith("studio_editor/") || route.startsWith("app_fullscreen/")
}

/**
 * Exact Kotlin Compose port of `.mobile-dock-wrap.is-canvas-dock`:
 * - Left island: 58dp circular Chat button (`.dock-chat-circle`) + notification badge
 * - Right island: 60dp tall 5-icon pill (`.mobile-dock-5pill`) with animated sliding 50dp circular active pill
 * Respects `.navigationBarsPadding()` strictly.
 */
@Composable
fun AllStarzFloatingDock(
    currentRoute: AllStarzRoute,
    badges: Lot1NotificationBadges,
    onNavigate: (AllStarzRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val isChatActive = currentRoute == AllStarzRoute.CHAT
    val activeTabIndex = DOCK_MAIN_TABS.indexOf(currentRoute)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Island: 58dp Circular Chat Button
            val chatBorderColor by animateColorAsState(
                targetValue = if (isChatActive) p.accentPrimary else p.glassBorder,
                animationSpec = tween(160),
                label = "chat_dock_border"
            )
            val chatIconColor by animateColorAsState(
                targetValue = if (isChatActive) p.textPrimary else p.textSecondary,
                animationSpec = tween(160),
                label = "chat_dock_icon"
            )
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = if (isChatActive) p.themeGlow else Color.Black.copy(alpha = 0.58f),
                        spotColor = if (isChatActive) p.themeGlow else Color.Black.copy(alpha = 0.65f)
                    )
                    .clip(CircleShape)
                    .background(p.dockBrush)
                    .drawBehind {
                        if (!p.isDarkPremium) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.34f),
                                start = Offset(size.width * 0.2f, 1.5f),
                                end = Offset(size.width * 0.8f, 1.5f),
                                strokeWidth = 2f
                            )
                        }
                    }
                    .border(1.dp, chatBorderColor, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onNavigate(AllStarzRoute.CHAT) },
                contentAlignment = Alignment.Center
            ) {
                StarzIcon(
                    name = "chat",
                    tint = chatIconColor,
                    size = 22.dp,
                    strokeWidthDp = 2f
                )
                if (badges.chat > 0) {
                    DockCountBadge(
                        count = badges.chat,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = 6.dp)
                    )
                }
            }

            // Right Island: 60dp 5-Icon Pill with Sliding Active Indicator
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 312.dp)
                    .height(60.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color.Black.copy(alpha = 0.62f),
                        spotColor = Color.Black.copy(alpha = 0.68f)
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.dockBrush)
                    .drawBehind {
                        if (!p.isDarkPremium) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.34f),
                                start = Offset(size.width * 0.08f, 1.5f),
                                end = Offset(size.width * 0.92f, 1.5f),
                                strokeWidth = 2f
                            )
                        }
                    }
                    .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 5.dp)
            ) {
                val innerWidth = maxWidth
                val slotWidth = innerWidth / DOCK_MAIN_TABS.size
                val pillSize = 50.dp
                val targetIndex = if (activeTabIndex >= 0) activeTabIndex else 0
                val pillOffsetX by animateDpAsState(
                    targetValue = (slotWidth * targetIndex) + (slotWidth - pillSize) / 2,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dock_active_pill_x"
                )

                // Sliding circular active pill matching `.dock-active-pill`
                if (activeTabIndex >= 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffsetX, y = 5.dp)
                            .size(pillSize)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.45f),
                                spotColor = Color.Black.copy(alpha = 0.45f)
                            )
                            .clip(CircleShape)
                            .background(p.dockActiveBg)
                            .drawBehind {
                                if (!p.isDarkPremium) {
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.38f),
                                        start = Offset(size.width * 0.25f, 1.5f),
                                        end = Offset(size.width * 0.75f, 1.5f),
                                        strokeWidth = 1.5f
                                    )
                                }
                            }
                            .border(1.dp, p.dockActiveBorder, CircleShape)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DOCK_MAIN_TABS.forEach { tab ->
                        val isActive = currentRoute == tab
                        val iconColor by animateColorAsState(
                            targetValue = when {
                                isActive && !p.isDark && !p.isDarkPremium -> p.accentPrimary
                                isActive -> p.textPrimary
                                else -> p.textMuted
                            },
                            animationSpec = tween(160),
                            label = "dock_icon_${tab.route}"
                        )
                        val badgeCount = when (tab) {
                            AllStarzRoute.APPS -> badges.apps
                            AllStarzRoute.MUSIC -> badges.music
                            else -> 0
                        }

                        Box(
                            modifier = Modifier
                                .width(slotWidth)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onNavigate(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon(
                                name = tab.iconName,
                                tint = iconColor,
                                size = 21.dp,
                                strokeWidthDp = if (isActive) 2.2f else 1.9f
                            )
                            if (badgeCount > 0) {
                                DockCountBadge(
                                    count = badgeCount,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-10).dp, y = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockCountBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val text = if (count > 9) "9+" else count.toString()
    Box(
        modifier = modifier
            .height(17.dp)
            .widthIn(min = 17.dp)
            .clip(CircleShape)
            .background(p.accentRose)
            .border(1.5.dp, p.bgPage, CircleShape)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 9.sp
        )
    }
}
