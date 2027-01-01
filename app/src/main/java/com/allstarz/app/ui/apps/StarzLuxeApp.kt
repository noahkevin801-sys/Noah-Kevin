package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.allstarz.app.core.engine.CareerEcosystemEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.roundToLong

/**
 * StarzLuxe — Patrimoine, Prestige & Lifestyle.
 * Immobilier de luxe, supercars, horlogerie & jets privés offrant des bonus permanents
 * d'Inspiration/mois, de Réputation et débloquant des contrats VIP Starz Brands.
 */
@Composable
fun StarzLuxeApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onBuyAsset: (catalogId: String) -> Unit,
    onSellAsset: (ownedId: String) -> Unit,
    onSetPrimaryResidence: (ownedId: String) -> Unit,
    onSignVipBrand: (vipId: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val gold = Color(0xFFFACC15)
    val amber = Color(0xFFD97706)
    val emerald = Color(0xFF10B981)
    val rose = Color(0xFFF43F5E)

    var activeTab by remember { mutableStateOf("real_estate") } // real_estate | vehicle | watch_jet | owned
    val status = remember(gameState.ownedLuxuryAssets, gameState.artist.cash) {
        CareerEcosystemEngine.computeLifestyleStatus(gameState)
    }
    val ownedCatalogIds = remember(gameState.ownedLuxuryAssets) {
        gameState.ownedLuxuryAssets.map { it.catalogId }.toSet()
    }

    StarzAppChrome(
        title = "StarzLuxe",
        subtitle = "Patrimoine, Prestige & Lifestyle",
        accentColor = gold,
        isOnline = isOnline,
        onBack = onBack,
        tabs = listOf(
            AppTabItem("real_estate", "Immobilier", "building"),
            AppTabItem("vehicle", "Véhicules", "flash"),
            AppTabItem("watch_jet", "Montres/Jets", "star"),
            AppTabItem("owned", "Mes Biens", "wallet")
        ),
        activeTabId = activeTab,
        onSelectTab = { activeTab = it },
        headerAction = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.glassSubtleBg)
                    .border(1.dp, gold.copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = Lot1Catalog.formatCurrencyEuro(gameState.artist.cash),
                    color = gold,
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
            // Lifestyle Status Summary Card
            LiquidGlassCard(cornerRadius = 22.dp, highlighted = true, contentPadding = PaddingValues(15.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Statut Lifestyle", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = status.tierLabel,
                                color = gold,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(gold.copy(alpha = 0.18f))
                                .border(1.dp, gold.copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Niveau VIP ${status.vipLevel}/3",
                                color = gold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill(
                            label = "Patrimoine",
                            value = Lot1Catalog.formatCurrencyEuro(status.totalAssetValue),
                            valueColor = gold,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Entretien/mois",
                            value = "-${Lot1Catalog.formatCurrencyEuro(status.monthlyUpkeep)}",
                            valueColor = if (status.monthlyUpkeep > 0L) rose else p.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Regen Insp.",
                            value = "+${status.monthlyInspBonus}%/m",
                            valueColor = emerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (activeTab == "owned") {
                Text(
                    text = "Mes Biens (${gameState.ownedLuxuryAssets.size})",
                    color = p.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (gameState.ownedLuxuryAssets.isEmpty()) {
                    StarzEmptyState(
                        icon = "star",
                        title = "Aucun bien acquis",
                        subtitle = "Investis dans un studio privé, une voiture ou une résidence de prestige pour booster ton Inspiration et ta Réputation.",
                        accent = gold
                    )
                } else {
                    gameState.ownedLuxuryAssets.forEach { owned ->
                        val resale = (owned.purchasePrice * 0.75).roundToLong()
                        val isPrimary = owned.id == gameState.primaryResidenceId || owned.isPrimaryResidence
                        LiquidGlassCard(
                            cornerRadius = 20.dp,
                            highlighted = isPrimary,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(owned.name, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            text = "+${owned.inspBonusMonthly}% Insp./mois · +${owned.repBonus} Rép. · -${Lot1Catalog.formatCurrencyEuro(owned.monthlyUpkeep)}/mois",
                                            color = p.textMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (isPrimary) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(gold.copy(alpha = 0.22f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Principale", color = gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (owned.category == "real_estate" && !isPrimary) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(gold.copy(alpha = 0.2f))
                                                .border(1.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                                .clickable { onSetPrimaryResidence(owned.id) }
                                                .padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Définir principale", color = gold, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(emerald.copy(alpha = 0.18f))
                                            .border(1.dp, emerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                            .clickable { onSellAsset(owned.id) }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Revendre (+${Lot1Catalog.formatCurrencyEuro(resale)})",
                                            color = emerald,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // VIP Contracts section inside Mes Biens as well
                VipBrandsUnlockedSection(
                    gameState = gameState,
                    vipLevel = status.vipLevel,
                    gold = gold,
                    emerald = emerald,
                    onSignVipBrand = onSignVipBrand
                )
            } else {
                val items = CareerEcosystemEngine.LUXURY_CATALOG.filter { it.category == activeTab }
                Text(
                    text = when (activeTab) {
                        "real_estate" -> "Immobilier de Prestige"
                        "vehicle" -> "Garage & Supercars"
                        else -> "Haute Horlogerie & Jets Privés"
                    },
                    color = p.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                items.forEach { item ->
                    val owned = item.id in ownedCatalogIds
                    val canAfford = gameState.artist.cash >= item.purchasePrice
                    LiquidGlassCard(cornerRadius = 22.dp, highlighted = owned, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(item.name, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(item.subtitle, color = p.textMuted, fontSize = 11.sp)
                                }
                                Text(
                                    text = Lot1Catalog.formatCurrencyEuro(item.purchasePrice),
                                    color = gold,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.perkSummary, color = emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(
                                        text = "-${Lot1Catalog.formatCurrencyEuro(item.monthlyUpkeep)}/m",
                                        color = p.textMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            owned -> emerald.copy(alpha = 0.22f)
                                            canAfford -> amber.copy(alpha = 0.9f)
                                            else -> Color(0xFF334155)
                                        }
                                    )
                                    .clickable(enabled = !owned && canAfford) { onBuyAsset(item.id) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        owned -> "Déjà dans ton patrimoine"
                                        canAfford -> "Acquérir (${Lot1Catalog.formatCurrencyEuro(item.purchasePrice)})"
                                        else -> "Fonds insuffisants"
                                    },
                                    color = if (owned) emerald else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                if (activeTab == "watch_jet") {
                    VipBrandsUnlockedSection(
                        gameState = gameState,
                        vipLevel = status.vipLevel,
                        gold = gold,
                        emerald = emerald,
                        onSignVipBrand = onSignVipBrand
                    )
                }
            }
        }
    }
}

@Composable
private fun VipBrandsUnlockedSection(
    gameState: AllStarzGameState,
    vipLevel: Int,
    gold: Color,
    emerald: Color,
    onSignVipBrand: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    Text(
        text = "Contrats VIP Starz Brands débloqués",
        color = p.textPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(top = 4.dp)
    )
    CareerEcosystemEngine.VIP_LUXURY_BRANDS.forEach { vip ->
        val unlocked = vipLevel >= vip.requiredVipTier
        val signed = vip.id in gameState.signedBrandIds
        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(vip.brandName, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(vip.title, color = p.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = "+${Lot1Catalog.formatCurrencyEuro(vip.payout)}",
                        color = if (unlocked) gold else p.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(vip.perks, color = p.textSecondary, fontSize = 10.5.sp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                signed -> Brush.horizontalGradient(listOf(emerald.copy(alpha = 0.2f), emerald.copy(alpha = 0.2f)))
                                unlocked -> Brush.horizontalGradient(listOf(Color(0xFFD97706), gold))
                                else -> Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF1E293B)))
                            }
                        )
                        .clickable(enabled = unlocked && !signed) { onSignVipBrand(vip.id) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            signed -> "Contrat VIP signé"
                            unlocked -> "Signer Contrat VIP (+${Lot1Catalog.formatCurrencyEuro(vip.payout)})"
                            else -> "Statut VIP ${vip.requiredVipTier} requis"
                        },
                        color = when {
                            signed -> emerald
                            unlocked -> Color(0xFF111827)
                            else -> p.textMuted
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
