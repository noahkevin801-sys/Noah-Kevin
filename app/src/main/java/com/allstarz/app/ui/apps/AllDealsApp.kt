package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.roundToLong

/**
 * Full Native AllDeals Marketplace & Official Contracts UI.
 */
@Composable
fun AllDealsApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSignDeal: (String) -> Unit,
    onCounterOfferDeal: (dealId: String, requestedAmount: Long) -> Unit,
    onRefuseDeal: (String) -> Unit
) {
    val bgRoot = Color(0xFF0C0F16)
    val bgCard = Color(0xFF151A25)
    val bgElevated = Color(0xFF1D2433)
    val indigo = Color(0xFF6366F1)
    val emerald = Color(0xFF10B981)
    val rose = Color(0xFFF43F5E)
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    var activeTab by remember { mutableStateOf("offers") } // offers | negotiate | active
    var kindFilter by remember { mutableStateOf("Tous") }
    var negotiatingDealId by remember { mutableStateOf<String?>(null) }
    var counterPct by remember { mutableFloatStateOf(1.15f) }

    val deals = catalogs.appsCatalog.dealMarketplace
    val kinds = remember(deals) { listOf("Tous") + deals.map { it.kind }.distinct() }
    val signedCount = gameState.signedDealIds.size
    val totalValue = deals.filter { it.id in gameState.signedDealIds }.sumOf { it.baseAmount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Contracts Top App Bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(bgElevated)
                        .border(1.dp, borderSubtle, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("back", Color.White, size = 16.dp)
                }
                Column {
                    Text(
                        text = "AllDeals",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Contrats officiels & licences" + if (isOnline) " · Synchro" else "",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(emerald.copy(alpha = 0.16f))
                    .border(1.dp, emerald.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "$signedCount actif(s)",
                    color = emerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Contract Portfolio Banner
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgCard)
                        .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                        .padding(13.dp)
                ) {
                    Column {
                        Text("Contrats signés", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                        Text("$signedCount / ${deals.size}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgCard)
                        .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                        .padding(13.dp)
                ) {
                    Column {
                        Text("Avances cumulées", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                        Text(Lot1Catalog.formatCurrencyEuro(totalValue), color = emerald, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            when (activeTab) {
                "offers" -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        kinds.forEach { k ->
                            val selected = kindFilter == k
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) indigo else bgCard)
                                    .border(1.dp, if (selected) indigo else borderSubtle, RoundedCornerShape(999.dp))
                                    .clickable { kindFilter = k }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(k.replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    deals.filter { kindFilter == "Tous" || it.kind == kindFilter }.forEach { d ->
                        val signed = d.id in gameState.signedDealIds
                        val neg = gameState.dealNegotiations.firstOrNull { it.dealId == d.id }
                        val refused = neg?.status == "refused"
                        val currentAmount = neg?.currentOffer ?: d.baseAmount
                        val artistPct = (100 - d.revSharePct).coerceIn(10, 95)
                        val readinessRatio = ((gameState.artist.hype / 100f) * 0.6f + if (signed) 0.4f else 0.2f).coerceIn(0.18f, 1f)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bgCard)
                                .border(
                                    1.2.dp,
                                    if (signed) emerald.copy(alpha = 0.65f) else borderSubtle,
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top Badges Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(indigo.copy(alpha = 0.22f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(d.kind.uppercase(), color = Color(0xFFA5B4FC), fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bgElevated)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text("${d.durationWeeks} sem.", color = Color(0xFF94A3B8), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            when {
                                                signed -> emerald.copy(alpha = 0.18f)
                                                refused -> rose.copy(alpha = 0.18f)
                                                else -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                                            }
                                        )
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = when {
                                            signed -> "CONTRAT ACTIF"
                                            refused -> "REFUSÉ"
                                            else -> "OFFRE OFFICIELLE"
                                        },
                                        color = when {
                                            signed -> emerald
                                            refused -> rose
                                            else -> Color(0xFFFBBF24)
                                        },
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            // Partner + Title
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(d.partner, color = Color(0xFFA5B4FC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(d.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            // Key Numbers Box: Advance + Royalty Split
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgElevated)
                                    .padding(11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("AVANCE IMMÉDIATE", color = Color(0xFF94A3B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "+${Lot1Catalog.formatCurrencyEuro(currentAmount)}",
                                        color = emerald,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("PARTAGE ROYALTIES", color = Color(0xFF94A3B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "$artistPct% Toi · ${d.revSharePct}% Part.",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Objective Progress Gauge
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Clauses & objectifs", color = Color(0xFFCBD5E1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("${(readinessRatio * 100).toInt()}%", color = indigo, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(readinessRatio)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (signed) emerald else indigo)
                                    )
                                }
                                Text(d.obligations, color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                            }

                            if (neg?.partnerReply?.isNotBlank() == true) {
                                Text("Réponse partenaire : ${neg.partnerReply}", color = Color(0xFF38BDF8), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }

                            if (!signed && !refused) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(emerald)
                                            .clickable { onSignDeal(d.id) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Signer le contrat", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(indigo.copy(alpha = 0.2f))
                                            .border(1.dp, indigo.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                            .clickable {
                                                negotiatingDealId = d.id
                                                counterPct = 1.18f
                                                activeTab = "negotiate"
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Renégocier", color = Color(0xFFA5B4FC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(rose.copy(alpha = 0.16f))
                                            .clickable { onRefuseDeal(d.id) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Refuser", color = rose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                "negotiate" -> {
                    val target = deals.firstOrNull { it.id == negotiatingDealId } ?: deals.firstOrNull { it.id !in gameState.signedDealIds }
                    if (target == null) {
                        StarzEmptyState("sliders", "Toutes les offres sont traitées", "Reviens plus tard pour de nouveaux contrats.", indigo)
                    } else {
                        val reqAmount = (target.baseAmount * counterPct).roundToLong()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Table de négociation", color = Color(0xFFA5B4FC), fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text("${target.partner} · ${target.title}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Offre initiale : ${Lot1Catalog.formatCurrencyEuro(target.baseAmount)}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Text("Ta contre-offre : ${Lot1Catalog.formatCurrencyEuro(reqAmount)} (+${((counterPct - 1f) * 100).toInt()}%)", color = emerald, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            Slider(
                                value = counterPct,
                                onValueChange = { counterPct = it },
                                valueRange = 1.0f..1.65f,
                                colors = SliderDefaults.colors(thumbColor = indigo, activeTrackColor = indigo)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(indigo)
                                    .clickable {
                                        onCounterOfferDeal(target.id, reqAmount)
                                        activeTab = "offers"
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Envoyer la contre-offre", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                else -> {
                    val activeDeals = deals.filter { it.id in gameState.signedDealIds }
                    if (activeDeals.isEmpty()) {
                        StarzEmptyState("shield", "Aucun contrat actif", "Signe un deal depuis l'onglet Offres.", indigo)
                    } else {
                        activeDeals.forEach { d ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgCard)
                                    .border(1.dp, emerald.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("${d.partner} · ${d.title}", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "${Lot1Catalog.formatCurrencyEuro(d.baseAmount)} · ${d.durationWeeks} sem. · ${d.obligations}",
                                    color = emerald,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Bottom Tabs
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(Color(0xFF10131C))
                .border(1.dp, borderSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("offers", "Offres", "briefcase"),
                Triple("negotiate", "Négo", "sliders"),
                Triple("active", "Contrats", "shield")
            ).forEach { (id, lbl, icon) ->
                val active = activeTab == id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { activeTab = id }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StarzIcon(icon, if (active) indigo else Color(0xFF7D8596), size = 19.dp)
                    Text(lbl, color = if (active) Color.White else Color(0xFF7D8596), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
