package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.CareerEcosystemEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * StarzAgency — Management & Staff Professionnel.
 * 4 rôles clés (Manager, Producteur Exécutif, Attaché de Presse, Agent de Tournée)
 * avec impact réel sur les revenus, la qualité Studio, la gestion AllDrama et le remplissage AllTicket.
 */
@Composable
fun StarzAgencyApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onRecruitStaff: (candidateId: String) -> Unit,
    onPromoteStaff: (roleId: String) -> Unit,
    onFireStaff: (roleId: String) -> Unit,
    onRefreshCandidates: () -> Unit
) {
    val p = LocalStarzPalette.current
    val steelBlue = Color(0xFF38BDF8)
    val midnightSilver = Color(0xFF94A3B8)
    val emerald = Color(0xFF10B981)
    val amber = Color(0xFFF59E0B)
    val rose = Color(0xFFF43F5E)

    var activeTab by remember { mutableStateOf("team") } // team | recruit
    var roleFilter by remember { mutableStateOf("all") }

    val monthlyPayroll = remember(gameState.agencyStaff) {
        gameState.agencyStaff.sumOf { it.monthlySalary }
    }
    val candidates = remember(gameState.agencyCandidates) {
        if (gameState.agencyCandidates.isNotEmpty()) gameState.agencyCandidates
        else CareerEcosystemEngine.generateAgencyCandidates(1)
    }

    StarzAppChrome(
        title = "StarzAgency",
        subtitle = "Management & Staff Professionnel",
        accentColor = steelBlue,
        isOnline = isOnline,
        onBack = onBack,
        tabs = listOf(
            AppTabItem("team", "Mon Équipe (${gameState.agencyStaff.size}/4)", "users"),
            AppTabItem("recruit", "Recruter", "search")
        ),
        activeTabId = activeTab,
        onSelectTab = { activeTab = it },
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSubtleBg)
                        .border(1.dp, steelBlue.copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${Lot1Catalog.formatCurrencyEuro(monthlyPayroll)}/m",
                        color = if (monthlyPayroll > 0L) amber else p.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.glassSubtleBg)
                        .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = Lot1Catalog.formatCurrencyEuro(gameState.artist.cash),
                        color = p.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Agency Bonuses Overview
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill(
                    label = "Bonus Contrats",
                    value = "+${((CareerEcosystemEngine.getAgencyDealMult(gameState) - 1.0) * 100.0).roundToInt()}%",
                    valueColor = emerald,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Qualité Studio",
                    value = "+${CareerEcosystemEngine.getAgencyQualityBonus(gameState)} pts",
                    valueColor = steelBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Salles AllTicket",
                    value = "+${((CareerEcosystemEngine.getAgencyTourFillBonus(gameState) - 1.0) * 100.0).roundToInt()}%",
                    valueColor = Color(0xFFA855F7),
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeTab == "team") {
                Text(
                    text = "Vue d'ensemble de l'Équipe",
                    color = p.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                CareerEcosystemEngine.AGENCY_ROLES.forEach { role ->
                    val member = gameState.agencyStaff.firstOrNull { it.roleId == role.id }
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        highlighted = member != null,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (member != null) steelBlue.copy(alpha = 0.22f) else p.statTrackBg)
                                        .border(1.dp, if (member != null) steelBlue.copy(alpha = 0.55f) else p.glassSubtleBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon(
                                        name = role.icon,
                                        tint = if (member != null) steelBlue else midnightSilver,
                                        size = 18.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(role.title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(role.impactLabel, color = p.textMuted, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (member != null) emerald.copy(alpha = 0.2f) else p.glassSubtleBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (member != null) member.tier else "Vacant",
                                        color = if (member != null) emerald else p.textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            if (member == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(steelBlue.copy(alpha = 0.18f))
                                        .border(1.dp, steelBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            roleFilter = role.id
                                            activeTab = "recruit"
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Recruter un ${role.shortTitle}",
                                        color = steelBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else {
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(member.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                                Text(member.specialty, color = p.textMuted, fontSize = 10.5.sp)
                                            }
                                            Text(
                                                text = "${Lot1Catalog.formatCurrencyEuro(member.monthlySalary)}/mois",
                                                color = amber,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Efficacité", color = p.textMuted, fontSize = 10.5.sp)
                                            Text("${member.skillPct}%", color = steelBlue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(p.statTrackBg)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(member.skillPct / 100f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(steelBlue)
                                            )
                                        }
                                    }
                                }

                                val promoCost = max(900L, member.monthlySalary * 2L)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(if (member.skillPct < 99) steelBlue.copy(alpha = 0.22f) else p.statTrackBg)
                                            .border(1.dp, if (member.skillPct < 99) steelBlue else p.glassSubtleBorder, RoundedCornerShape(13.dp))
                                            .clickable(enabled = member.skillPct < 99) { onPromoteStaff(role.id) }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (member.skillPct >= 99) "Niveau Max"
                                            else "Promouvoir (${Lot1Catalog.formatCurrencyEuro(promoCost)})",
                                            color = if (member.skillPct < 99) steelBlue else p.textMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(rose.copy(alpha = 0.18f))
                                            .border(1.dp, rose.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                                            .clickable { onFireStaff(role.id) }
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Licencier", color = rose, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recruter un spécialiste",
                        color = p.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.glassSubtleBg)
                            .border(1.dp, steelBlue.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                            .clickable(onClick = onRefreshCandidates)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("Actualiser", color = steelBlue, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Role filter pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf("all" to "Tous") + CareerEcosystemEngine.AGENCY_ROLES.map { it.id to it.shortTitle }
                    filters.forEach { (id, lbl) ->
                        val active = roleFilter == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) steelBlue.copy(alpha = 0.24f) else p.glassSubtleBg)
                                .border(1.dp, if (active) steelBlue else p.glassSubtleBorder, RoundedCornerShape(999.dp))
                                .clickable { roleFilter = id }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = lbl,
                                color = if (active) Color.White else p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val filteredCandidates = candidates.filter { roleFilter == "all" || it.roleId == roleFilter }
                filteredCandidates.forEach { cand ->
                    val roleTitle = CareerEcosystemEngine.AGENCY_ROLES.firstOrNull { it.id == cand.roleId }?.title ?: "Spécialiste"
                    val tierColor = when (cand.tier) {
                        "Légendaire" -> Color(0xFFFACC15)
                        "Confirmé" -> steelBlue
                        else -> emerald
                    }
                    val canAfford = gameState.artist.cash >= cand.signingFee
                    val existingOnSlot = gameState.agencyStaff.firstOrNull { it.roleId == cand.roleId }

                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    InitialsAvatar(name = cand.name, color = tierColor, sizeDp = 40)
                                    Column {
                                        Text(cand.name, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("$roleTitle · ${cand.specialty}", color = p.textMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tierColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("${cand.tier} · ${cand.skillPct}%", color = tierColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Prime signature : ${Lot1Catalog.formatCurrencyEuro(cand.signingFee)}", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Salaire : ${Lot1Catalog.formatCurrencyEuro(cand.monthlySalary)}/mois", color = amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (canAfford) Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF2563EB)))
                                        else Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF334155)))
                                    )
                                    .clickable(enabled = canAfford) {
                                        onRecruitStaff(cand.id)
                                        activeTab = "team"
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        !canAfford -> "Budget insuffisant (${Lot1Catalog.formatCurrencyEuro(cand.signingFee)})"
                                        existingOnSlot != null -> "Recruter & remplacer ${existingOnSlot.name}"
                                        else -> "Recruter (${Lot1Catalog.formatCurrencyEuro(cand.signingFee)})"
                                    },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
