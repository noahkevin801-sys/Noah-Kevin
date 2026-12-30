package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.roundToLong

/**
 * Full Native AllDeals Marketplace & Negotiation App:
 * Dashboard | Offres (par catégorie) | Négociations (accepter / refuser / contre-offre) | Contrats.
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
    val p = LocalStarzPalette.current
    val accent = Color(0xFF6366F1)
    var activeTab by remember { mutableStateOf("offers") }
    var kindFilter by remember { mutableStateOf("Tous") }
    var negotiatingDealId by remember { mutableStateOf<String?>(null) }
    var counterPct by remember { mutableFloatStateOf(1.15f) }

    val deals = catalogs.appsCatalog.dealMarketplace
    val kinds = remember(deals) { listOf("Tous") + deals.map { it.kind }.distinct() }
    val signedCount = gameState.signedDealIds.size
    val totalValue = deals.filter { it.id in gameState.signedDealIds }.sumOf { it.baseAmount }

    val tabs = listOf(
        AppTabItem("offers", "Offres", "briefcase"),
        AppTabItem("negotiate", "Négo", "sliders"),
        AppTabItem("active", "Contrats", "shield")
    )

    StarzAppChrome(
        title = "AllDeals",
        subtitle = "$signedCount contrat(s) actif(s) · ${Lot1Catalog.formatCurrencyEuro(totalValue)}",
        accentColor = accent,
        isOnline = isOnline,
        onBack = onBack,
        tabs = tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("Signés", "$signedCount/${deals.size}", p.accentEmerald, Modifier.weight(1f))
                MetricPill("Valeur signée", Lot1Catalog.formatCurrencyEuro(totalValue), accent, Modifier.weight(1f))
            }

            when (activeTab) {
                "offers" -> {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        kinds.forEach { k ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = kindFilter == k,
                                onClick = { kindFilter = k },
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(k.replaceFirstChar { it.uppercase() }, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    deals.filter { kindFilter == "Tous" || it.kind == kindFilter }.forEach { d ->
                        val signed = d.id in gameState.signedDealIds
                        val neg = gameState.dealNegotiations.firstOrNull { it.dealId == d.id }
                        val refused = neg?.status == "refused"
                        val currentAmount = neg?.currentOffer ?: d.baseAmount
                        LiquidGlassCard(cornerRadius = 19.dp, highlighted = signed, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${d.partner} · ${d.title}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("${d.kind.uppercase()} · ${d.durationWeeks} sem. · Rev. ${d.revSharePct}%", color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                    Text(
                                        if (signed) "ACTIF" else if (refused) "REFUSÉ" else "+${Lot1Catalog.formatCurrencyEuro(currentAmount)}",
                                        color = if (signed) p.accentEmerald else if (refused) p.accentRose else accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(d.obligations, color = p.textSecondary, fontSize = 11.5.sp)
                                if (neg?.partnerReply?.isNotBlank() == true) {
                                    Text("Réponse : ${neg.partnerReply}", color = p.accentSky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                if (!signed && !refused) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(p.accentEmerald)
                                                .clickable { onSignDeal(d.id) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Accepter", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(accent.copy(alpha = 0.24f))
                                                .clickable {
                                                    negotiatingDealId = d.id
                                                    counterPct = 1.18f
                                                    activeTab = "negotiate"
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Négocier", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(p.accentRose.copy(alpha = 0.22f))
                                                .clickable { onRefuseDeal(d.id) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Refuser", color = p.accentRose, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "negotiate" -> {
                    val target = deals.firstOrNull { it.id == negotiatingDealId } ?: deals.firstOrNull { it.id !in gameState.signedDealIds }
                    if (target == null) {
                        StarzEmptyState("sliders", "Toutes les offres sont traitées", "Reviens plus tard pour de nouveaux contrats.", accent)
                    } else {
                        val reqAmount = (target.baseAmount * counterPct).roundToLong()
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("Négociation : ${target.partner}", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                Text(target.title, color = p.textSecondary, fontSize = 12.5.sp)
                                Text("Offre initiale : ${Lot1Catalog.formatCurrencyEuro(target.baseAmount)}", color = p.textMuted, fontSize = 11.5.sp)
                                Text("Ta contre-offre : ${Lot1Catalog.formatCurrencyEuro(reqAmount)} (+${((counterPct - 1f) * 100).toInt()}%)", color = accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Slider(
                                    value = counterPct,
                                    onValueChange = { counterPct = it },
                                    valueRange = 1.0f..1.65f,
                                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(accent)
                                        .clickable {
                                            onCounterOfferDeal(target.id, reqAmount)
                                            activeTab = "offers"
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Envoyer la contre-offre", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    val activeDeals = deals.filter { it.id in gameState.signedDealIds }
                    if (activeDeals.isEmpty()) {
                        StarzEmptyState("shield", "Aucun contrat actif", "Signe un deal depuis l'onglet Offres.", accent)
                    } else {
                        activeDeals.forEach { d ->
                            LiquidGlassCard(cornerRadius = 18.dp, highlighted = true, contentPadding = PaddingValues(13.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${d.partner} · ${d.title}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${Lot1Catalog.formatCurrencyEuro(d.baseAmount)} · ${d.durationWeeks} sem. · ${d.obligations}", color = p.accentEmerald, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
