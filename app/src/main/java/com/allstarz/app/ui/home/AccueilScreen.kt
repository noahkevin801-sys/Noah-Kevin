package com.allstarz.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.allstarz.app.core.design.AssetOrUriImage
import com.allstarz.app.core.design.DayWeekMonthPillButton
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassStatBar
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.lot1.Lot1NewsTarget
import com.allstarz.app.ui.lot1.Lot1UiState
import com.allstarz.app.ui.navigation.AllStarzRoute
import kotlinx.coroutines.delay

/**
 * Pixel-faithful Kotlin Compose port of `renderAccueil()` (`script.js` lines 11787-12002)
 * and `.accueil-*` (`style.css` lines 6665-7085).
 */
@Composable
fun AccueilScreen(
    state: Lot1UiState,
    onAdvanceTime: (String) -> Unit,
    onTrainSkill: (String) -> Unit,
    onClaimMission: (String) -> Unit,
    onSelectAvatar: (String) -> Unit,
    onDismissTimeSummary: () -> Unit,
    onClearFeedback: () -> Unit,
    onNavigateTab: (AllStarzRoute) -> Unit,
    onOpenQuickApp: (String) -> Unit,
    onOpenDrama: () -> Unit = {},
    hasActiveDrama: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val artist = state.artist
    val newsItems = state.newsFeed

    var showCoachingModal by remember { mutableStateOf(false) }
    var showAvatarModal by remember { mutableStateOf(false) }
    var showFanModal by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackBanner) {
        if (state.feedbackBanner != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row: Date Pill + Jour + Semaine
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = artist.formattedDate,
                                color = p.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        DayWeekMonthPillButton(
                            text = "Jour",
                            onClick = { onAdvanceTime("day") },
                            minHeight = 48.dp,
                            minWidth = 68.dp,
                            fontSizeSp = 14.5f,
                            horizontalPadding = 14.dp
                        )
                        DayWeekMonthPillButton(
                            text = "Semaine",
                            onClick = { onAdvanceTime("week") },
                            minHeight = 48.dp,
                            minWidth = 76.dp,
                            fontSizeSp = 13f,
                            horizontalPadding = 12.dp
                        )
                    }
                }

                // Row 2: Identity Hero Card (1.18fr) + Overlapping Cash / Mois Pill (1fr)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1.18f)
                            .height(78.dp),
                        cornerRadius = 999.dp,
                        shimmer = true,
                        contentPadding = PaddingValues(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // Gradient-ring avatar button w/ white + badge
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { showAvatarModal = true }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .shadow(
                                            elevation = 10.dp,
                                            shape = CircleShape,
                                            ambientColor = p.themeGlow,
                                            spotColor = p.themeGlow
                                        )
                                        .clip(CircleShape)
                                        .background(p.ringGradient)
                                        .padding(2.dp)
                                ) {
                                    AssetOrUriImage(
                                        pathOrUri = artist.avatarUrl,
                                        contentDescription = artist.stageName,
                                        fallbackInitials = artist.stageName,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(p.glassSubtleBg)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(21.dp)
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 1.dp, y = 1.dp)
                                        .shadow(4.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(Color(0xEBF1F5F9))
                                        .border(1.5.dp, Color(0xF5FFFFFF), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon(
                                        name = "plus",
                                        tint = Color(0xFF0B0D14),
                                        size = 12.dp,
                                        strokeWidthDp = 2.6f
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = artist.stageName,
                                    color = p.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    letterSpacing = (-0.25).sp
                                )
                                Text(
                                    text = "Tu as ${artist.age} ans",
                                    color = p.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Cash card overlapped on right edge by "Mois" pill
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 14.dp)
                                .height(78.dp),
                            cornerRadius = 999.dp,
                            onClick = { onOpenQuickApp("allbank") },
                            contentPadding = PaddingValues(start = 12.dp, end = 48.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = Lot1Catalog.formatCurrencyEuro(artist.cash),
                                    color = p.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    letterSpacing = (-0.3).sp
                                )
                            }
                        }

                        DayWeekMonthPillButton(
                            text = "Mois",
                            onClick = { onAdvanceTime("month") },
                            minHeight = 52.dp,
                            minWidth = 64.dp,
                            fontSizeSp = 14f,
                            horizontalPadding = 14.dp,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .zIndex(3f)
                        )
                    }
                }

                // Row 3: 4 Exact Gleaming Gauges (Vie, Inspiration, Popularité, Réputation)
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 15.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccueilStatRow(
                            label = "Vie",
                            percent = artist.lifePercent,
                            onClick = { showCoachingModal = true }
                        )
                        AccueilStatRow(
                            label = "Inspiration",
                            percent = artist.inspiration,
                            onClick = { showCoachingModal = true }
                        )
                        AccueilStatRow(
                            label = "Popularité",
                            percent = artist.popularityPercent,
                            onClick = { onNavigateTab(AllStarzRoute.APPS) }
                        )
                        AccueilStatRow(
                            label = "Réputation",
                            percent = artist.reputationPercent,
                            onClick = { onNavigateTab(AllStarzRoute.CHARTS) }
                        )
                    }
                }

                // Row 4 Split (1.85fr / 0.92fr): Actualités + 3 Stacked KPI Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(332.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    // Left: Actualités scrollable Liquid Glass card
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1.85f)
                            .fillMaxHeight(),
                        cornerRadius = 30.dp,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { onOpenQuickApp("allpress") },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Actualités",
                                    color = p.textPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                )
                            }

                            if (newsItems.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    newsItems.forEach { item ->
                                        LiquidGlassSubtleCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 14.dp,
                                            priority = item.priority,
                                            onClick = {
                                                when (item.target) {
                                                    Lot1NewsTarget.CLAIM_MISSION -> item.missionId?.let(onClaimMission)
                                                    Lot1NewsTarget.FAN_MODAL -> {
                                                        if (hasActiveDrama) onOpenDrama() else showFanModal = true
                                                    }
                                                    Lot1NewsTarget.MUSIC -> onNavigateTab(AllStarzRoute.MUSIC)
                                                    Lot1NewsTarget.CHARTS -> onNavigateTab(AllStarzRoute.CHARTS)
                                                    Lot1NewsTarget.APPS -> onNavigateTab(AllStarzRoute.APPS)
                                                    Lot1NewsTarget.ALLPRESS -> onOpenQuickApp("allpress")
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = item.title,
                                                        color = p.textPrimary,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        lineHeight = 14.sp
                                                    )
                                                    if (item.subtitle.isNotBlank()) {
                                                        Text(
                                                            text = item.subtitle,
                                                            color = p.textMuted,
                                                            fontSize = 10.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (item.meta.isNotBlank()) {
                                                    Text(
                                                        text = item.meta,
                                                        color = p.accentSky,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                LiquidGlassSubtleCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    cornerRadius = 16.dp,
                                    onClick = { onOpenQuickApp("allpress") }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Aucune actualité pour l’instant · Ouvrir AllPress",
                                            color = p.textMuted,
                                            fontSize = 11.5.sp,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right: 3 stacked KPI cards (Fans, Auditeurs, Abonné(s))
                    Column(
                        modifier = Modifier
                            .weight(0.92f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        AccueilKpiCard(
                            value = Lot1Catalog.formatCompactNumber(artist.fans),
                            label = "Fans",
                            onClick = { showFanModal = true },
                            modifier = Modifier.weight(1f)
                        )
                        AccueilKpiCard(
                            value = Lot1Catalog.formatCompactNumber(artist.monthlyListeners),
                            label = "Auditeurs",
                            onClick = { onOpenQuickApp("alltify") },
                            modifier = Modifier.weight(1f)
                        )
                        val subs = artist.subscribersCount
                        AccueilKpiCard(
                            value = Lot1Catalog.formatCompactNumber(subs),
                            label = if (subs > 1L) "Abonnés" else "Abonné",
                            onClick = { onOpenQuickApp("allgram") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Transient glass feedback toast above dock
        AnimatedVisibility(
            visible = state.feedbackBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp, start = 20.dp, end = 20.dp)
        ) {
            state.feedbackBanner?.let { message ->
                LiquidGlassCard(
                    cornerRadius = 999.dp,
                    highlighted = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = message,
                        color = p.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showCoachingModal) {
        CoachingAndMissionsModal(
            artist = artist,
            missions = state.missions,
            onTrainSkill = onTrainSkill,
            onClaimMission = onClaimMission,
            onDismiss = { showCoachingModal = false }
        )
    }

    if (showAvatarModal) {
        AvatarPickerModal(
            currentAvatarUrl = artist.avatarUrl,
            artistName = artist.stageName,
            onSelectAvatar = onSelectAvatar,
            onDismiss = { showAvatarModal = false }
        )
    }

    if (showFanModal) {
        FanbaseQuickModal(
            artist = artist,
            onDismiss = { showFanModal = false }
        )
    }

    TimeTransitionOverlay(
        transitionState = state.timeTransition,
        onDismissSummary = onDismissTimeSummary
    )
}

@Composable
private fun AccueilStatRow(
    label: String,
    percent: Int,
    onClick: () -> Unit
) {
    val p = LocalStarzPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            color = p.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.widthIn(min = 84.dp)
        )
        LiquidGlassStatBar(
            percent = percent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AccueilKpiCard(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
        ) {
            Text(
                text = value,
                color = p.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                color = p.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}
