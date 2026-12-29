package com.allstarz.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.allstarz.app.core.design.AssetOrUriImage
import com.allstarz.app.core.design.DayWeekMonthPillButton
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.ui.lot1.Lot1ArtistState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.lot1.Lot1Mission
import com.allstarz.app.ui.lot1.Lot1TimeDeltaSummary
import com.allstarz.app.ui.lot1.Lot1TimeTransitionState

@Composable
fun CoachingAndMissionsModal(
    artist: Lot1ArtistState,
    missions: List<Lot1Mission>,
    onTrainSkill: (String) -> Unit,
    onClaimMission: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStarzPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coaching, Repos & Missions",
                                color = p.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Vie ${artist.energy}/${artist.maxEnergy} · Inspiration ${artist.inspiration}/100 · 80 € & 15 Vie par séance",
                                color = p.textMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        CloseCircleButton(onClick = onDismiss)
                    }

                    // Rest CTA matching `data-skill="rest"`
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.accentEmerald.copy(alpha = 0.18f))
                            .border(1.dp, p.accentEmerald.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .clickable { onTrainSkill("rest") }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Repos (+38 Vie · +24 Insp.)",
                            color = p.accentEmerald,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // 4 Skill Cards matching `grid-4` in `renderCoachingAndMissionsHtml`
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val skills = listOf(
                            Triple("vocals", "Voix", artist.skills.vocals),
                            Triple("writing", "Plume", artist.skills.writing),
                            Triple("production", "Prod", artist.skills.production),
                            Triple("stage", "Scène", artist.skills.stage)
                        )
                        skills.forEach { (key, label, value) ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 16.dp,
                                onClick = { onTrainSkill(key) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = label,
                                        color = p.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = value.toString(),
                                        color = p.textPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Missions & Objectifs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Missions & Objectifs",
                            color = p.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${missions.count { it.claimed }}/${missions.size}",
                            color = p.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        missions.forEach { mission ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                priority = mission.completed && !mission.claimed,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = mission.title,
                                            color = p.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${mission.description} · +${Lot1Catalog.formatCurrencyEuro(mission.rewardCash)}",
                                            color = p.textMuted,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp
                                        )
                                    }

                                    when {
                                        mission.claimed -> Text(
                                            text = "Validé",
                                            color = p.accentEmerald,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        mission.completed -> Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(p.accentPrimary)
                                                .clickable { onClaimMission(mission.id) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = "Récupérer",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        else -> Text(
                                            text = "${Lot1Catalog.formatCompactNumber(mission.currentValue)}/${Lot1Catalog.formatCompactNumber(mission.targetValue)}",
                                            color = p.textMuted,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarPickerModal(
    currentAvatarUrl: String,
    artistName: String,
    onSelectAvatar: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStarzPalette.current
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onSelectAvatar(uri.toString())
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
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
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo de profil",
                                color = p.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Choisis un portrait All Starz ou importe ta photo.",
                                color = p.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        CloseCircleButton(onClick = onDismiss)
                    }

                    // 2 rows x 3 cols of the 6 exact original JPG portraits
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Lot1Catalog.ARTIST_AVATARS.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { option ->
                                    val selected = currentAvatarUrl == option.assetPath
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (selected) p.accentPrimary.copy(alpha = 0.16f) else p.glassSubtleBg)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) p.accentPrimary else p.glassSubtleBorder,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                onSelectAvatar(option.assetPath)
                                                onDismiss()
                                            }
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AssetOrUriImage(
                                            pathOrUri = option.assetPath,
                                            contentDescription = option.label,
                                            fallbackInitials = artistName,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Text(
                                            text = option.label,
                                            color = if (selected) p.accentPrimary else p.textSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.glassSubtleBg)
                            .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                            .clickable { galleryLauncher.launch("image/*") }
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StarzIcon(name = "upload", tint = p.textPrimary, size = 18.dp)
                        Text(
                            text = "Importer depuis la galerie",
                            color = p.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FanbaseQuickModal(
    artist: Lot1ArtistState,
    onDismiss: () -> Unit
) {
    val p = LocalStarzPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Communauté & Fans",
                            color = p.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        CloseCircleButton(onClick = onDismiss)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassSubtleCard(modifier = Modifier.weight(1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(Lot1Catalog.formatFullNumber(artist.fans), color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Fans", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        LiquidGlassSubtleCard(modifier = Modifier.weight(1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(Lot1Catalog.formatFullNumber(artist.subscribersCount), color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                                Text(if (artist.subscribersCount > 1) "Abonnés" else "Abonné", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Les événements fans complets (lives, Q&A, meets, fidélisation AllGram/AllX/AllTok) sont intégrés au moteur central du LOT 2 et dans les apps sociales du LOT 5.",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    DayWeekMonthPillButton(
                        text = "Fermer",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun TimeTransitionOverlay(
    transitionState: Lot1TimeTransitionState,
    onDismissSummary: () -> Unit
) {
    if (!transitionState.isRunning && transitionState.summary == null) return
    val p = LocalStarzPalette.current

    Dialog(
        onDismissRequest = { if (!transitionState.isRunning) onDismissSummary() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !transitionState.isRunning)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.70f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (!transitionState.isRunning) onDismissSummary() }
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (transitionState.isRunning) {
                val infinite = rememberInfiniteTransition(label = "time_ring")
                val angle by infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 900, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "time_ring_angle"
                )
                LiquidGlassCard(
                    modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer { rotationZ = angle }
                        ) {
                            drawCircle(
                                color = p.glassBorder,
                                style = Stroke(width = 6.dp.toPx())
                            )
                            drawArc(
                                brush = p.accentGradient,
                                startAngle = -90f,
                                sweepAngle = 115f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = transitionState.label,
                            color = p.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val summary: Lot1TimeDeltaSummary = transitionState.summary ?: return@Box
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = summary.periodLabel,
                                    color = p.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = summary.newDateLabel,
                                    color = p.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            CloseCircleButton(onClick = onDismissSummary)
                        }

                        LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DeltaLine("Trésorerie", signedEuro(summary.cashDelta), summary.cashDelta >= 0)
                                DeltaLine("Vie", "${signedInt(summary.energyDelta)}%", summary.energyDelta >= 0)
                                DeltaLine("Inspiration", "${signedInt(summary.inspirationDelta)}%", summary.inspirationDelta >= 0)
                                DeltaLine("Fans", signedLong(summary.fansDelta), summary.fansDelta >= 0)
                                if (summary.listenersDelta != 0L) {
                                    DeltaLine("Auditeurs", signedLong(summary.listenersDelta), summary.listenersDelta >= 0)
                                }
                            }
                        }

                        Text(
                            text = summary.highlightNote,
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        DayWeekMonthPillButton(
                            text = "Continuer",
                            onClick = onDismissSummary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaLine(label: String, value: String, positive: Boolean) {
    val p = LocalStarzPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Text(
            value,
            color = if (positive) p.accentEmerald else p.accentRose,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun CloseCircleButton(onClick: () -> Unit) {
    val p = LocalStarzPalette.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(p.glassSubtleBg)
            .border(1.dp, p.glassSubtleBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        StarzIcon(name = "close", tint = p.textPrimary, size = 16.dp)
    }
}

private fun signedEuro(delta: Long): String {
    val prefix = if (delta > 0) "+" else ""
    return "$prefix${Lot1Catalog.formatCurrencyEuro(delta)}"
}

private fun signedInt(delta: Int): String = if (delta > 0) "+$delta" else "$delta"

private fun signedLong(delta: Long): String = if (delta > 0) "+${Lot1Catalog.formatCompactNumber(delta)}" else Lot1Catalog.formatCompactNumber(delta)
