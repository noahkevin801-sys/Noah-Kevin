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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.allstarz.app.core.engine.CareerEcosystemEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.roundToLong

/**
 * StarzMerch — Marque & Merchandising Officiel.
 * Permet de créer des drops liés aux projets/tournées avec suivi des stocks,
 * marges et ventes hebdomadaires autonomes synchronisées avec AllFinance.
 */
@Composable
fun StarzMerchApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onLaunchMerchDrop: (
        itemType: String,
        linkedProjectId: String,
        linkedProjectTitle: String,
        qualityTier: String,
        unitPrice: Long
    ) -> Unit
) {
    val p = LocalStarzPalette.current
    val violet = Color(0xFFA855F7)
    val magenta = Color(0xFFEC4899)
    val emerald = Color(0xFF10B981)
    val amber = Color(0xFFF59E0B)
    val rose = Color(0xFFF43F5E)

    var activeTab by remember { mutableStateOf("create") } // create | collections
    var selectedItem by remember { mutableStateOf(CareerEcosystemEngine.MERCH_ITEM_SPECS.first()) }
    var selectedQuality by remember { mutableStateOf("Standard") }
    var unitPrice by remember { mutableLongStateOf(selectedItem.defaultPrice) }

    val linkableProjects = remember(gameState.tours, gameState.projects, gameState.songs) {
        val list = mutableListOf<Pair<String, String>>()
        list += "" to "Collection Signature (${gameState.artist.stageName})"
        gameState.tours.take(3).forEach { t ->
            list += t.id to "Tournée · ${t.name}"
        }
        gameState.projects.take(4).forEach { pr ->
            list += pr.id to "Projet · ${pr.title}"
        }
        gameState.songs.filter { it.released }.take(5).forEach { s ->
            list += s.id to "Single · ${s.title}"
        }
        list
    }
    var selectedProjectPair by remember(linkableProjects) { mutableStateOf(linkableProjects.first()) }

    val hasLinkedTour = gameState.tours.any { it.id == selectedProjectPair.first && it.status == "active" }
    val estimate = remember(gameState, selectedItem, selectedQuality, unitPrice, hasLinkedTour) {
        CareerEcosystemEngine.estimateMerchDrop(
            state = gameState,
            itemType = selectedItem.id,
            qualityTier = selectedQuality,
            unitPrice = unitPrice,
            hasLinkedTour = hasLinkedTour
        )
    }
    val loyaltyIndex = remember(gameState.globalSimulation, gameState.merchDrops) {
        CareerEcosystemEngine.computeMerchLoyaltyIndex(gameState)
    }

    StarzAppChrome(
        title = "StarzMerch",
        subtitle = "Marque & Merchandising Officiel",
        accentColor = magenta,
        isOnline = isOnline,
        onBack = onBack,
        tabs = listOf(
            AppTabItem("create", "Lancer un Drop", "plus"),
            AppTabItem("collections", "Collections (${gameState.merchDrops.size})", "layers")
        ),
        activeTabId = activeTab,
        onSelectTab = { activeTab = it },
        headerAction = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.glassSubtleBg)
                    .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = Lot1Catalog.formatCurrencyEuro(gameState.artist.cash),
                    color = p.textPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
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
            // 3 Top KPIs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill(
                    label = "Revenus Merch totaux",
                    value = Lot1Catalog.formatCurrencyEuro(gameState.merchTotalRevenue),
                    valueColor = emerald,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Articles vendus",
                    value = Lot1Catalog.formatCompactNumber(gameState.merchTotalUnitsSold.toLong()),
                    valueColor = violet,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Fidélité fans",
                    value = "$loyaltyIndex%",
                    valueColor = magenta,
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeTab == "create") {
                LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(15.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Lancer une nouvelle collection (Drop)",
                            color = p.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        // Item type chips
                        Text("Type d'article", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CareerEcosystemEngine.MERCH_ITEM_SPECS.forEach { item ->
                                val active = selectedItem.id == item.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) magenta.copy(alpha = 0.24f) else p.glassSubtleBg)
                                        .border(1.dp, if (active) magenta else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedItem = item
                                            unitPrice = item.defaultPrice
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = item.label,
                                        color = if (active) Color.White else p.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Linked project chips
                        Text("Projet ou tournée associée", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            linkableProjects.forEach { pair ->
                                val active = selectedProjectPair.first == pair.first && selectedProjectPair.second == pair.second
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) violet.copy(alpha = 0.26f) else p.glassSubtleBg)
                                        .border(1.dp, if (active) violet else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                        .clickable { selectedProjectPair = pair }
                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = pair.second,
                                        color = if (active) Color.White else p.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Quality selector
                        Text("Qualité de confection", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CareerEcosystemEngine.MERCH_QUALITY_SPECS.forEach { q ->
                                val active = selectedQuality == q.id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) violet.copy(alpha = 0.24f) else p.glassSubtleBg)
                                        .border(1.dp, if (active) violet else p.glassSubtleBorder, RoundedCornerShape(14.dp))
                                        .clickable { selectedQuality = q.id }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = q.label,
                                        color = if (active) Color.White else p.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // Price slider
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Prix de vente unitaire", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = Lot1Catalog.formatCurrencyEuro(unitPrice),
                                    color = magenta,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Slider(
                                value = unitPrice.toFloat(),
                                onValueChange = { unitPrice = it.roundToLong() },
                                valueRange = selectedItem.minPrice.toFloat()..selectedItem.maxPrice.toFloat(),
                                colors = SliderDefaults.colors(thumbColor = magenta, activeTrackColor = violet)
                            )
                        }

                        // Live Economics Preview
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Coût unitaire / Stock initial", color = p.textMuted, fontSize = 11.sp)
                                    Text(
                                        "${Lot1Catalog.formatCurrencyEuro(estimate.unitCost)} · ${estimate.initialStock} u.",
                                        color = p.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Marge unitaire nette", color = p.textMuted, fontSize = 11.sp)
                                    Text(
                                        text = "${if (estimate.unitMargin >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(estimate.unitMargin)}/u",
                                        color = if (estimate.unitMargin > 0) emerald else rose,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Demande estimée (fans & hype)", color = p.textMuted, fontSize = 11.sp)
                                    Text(
                                        text = "~${estimate.estimatedWeeklyUnits} ventes / sem.",
                                        color = violet,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Coût de production total", color = p.textMuted, fontSize = 11.sp)
                                    Text(
                                        text = "-${Lot1Catalog.formatCurrencyEuro(estimate.upfrontCost)}",
                                        color = amber,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        val canAfford = gameState.artist.cash >= estimate.upfrontCost
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (canAfford) Brush.horizontalGradient(listOf(violet, magenta))
                                    else Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF334155)))
                                )
                                .clickable(enabled = canAfford) {
                                    onLaunchMerchDrop(
                                        selectedItem.id,
                                        selectedProjectPair.first,
                                        selectedProjectPair.second,
                                        selectedQuality,
                                        unitPrice
                                    )
                                    activeTab = "collections"
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (canAfford) "Lancer le Drop (-${Lot1Catalog.formatCurrencyEuro(estimate.upfrontCost)})"
                                else "Fonds insuffisants (${Lot1Catalog.formatCurrencyEuro(estimate.upfrontCost)} requis)",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Collections actives & Historique",
                    color = p.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (gameState.merchDrops.isEmpty()) {
                    StarzEmptyState(
                        icon = "layers",
                        title = "Aucune collection lancée",
                        subtitle = "Crée ton premier drop de T-shirts, hoodies ou vinyles collector.",
                        accent = magenta
                    )
                } else {
                    gameState.merchDrops.forEach { drop ->
                        val statusColor = when (drop.status) {
                            "Sold Out" -> emerald
                            "Presque épuisé" -> amber
                            else -> Color(0xFF38BDF8)
                        }
                        val soldFraction = if (drop.initialStock > 0) {
                            (drop.initialStock - drop.remainingStock).toFloat() / drop.initialStock.toFloat()
                        } else 1f

                        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = drop.itemType,
                                            color = p.textPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "${drop.linkedProjectTitle} · ${drop.qualityTier} · ${Lot1Catalog.formatCurrencyEuro(drop.unitPrice)}",
                                            color = p.textMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(statusColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(drop.status, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }

                                // Stock progress bar
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = "Écoulés : ${drop.unitsSoldTotal} / ${drop.initialStock} (${drop.remainingStock} restants)",
                                            color = p.textSecondary,
                                            fontSize = 11.sp
                                        )
                                        if (drop.unitsSoldLastPeriod > 0) {
                                            Text(
                                                text = "+${drop.unitsSoldLastPeriod} cette sem.",
                                                color = violet,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.statTrackBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(soldFraction.coerceIn(0.03f, 1f))
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Brush.horizontalGradient(listOf(violet, magenta)))
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Revenus générés : ${Lot1Catalog.formatCurrencyEuro(drop.totalRevenue)}",
                                        color = emerald,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Satisfaction ${drop.satisfactionScore}%",
                                        color = p.textMuted,
                                        fontSize = 11.sp,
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
