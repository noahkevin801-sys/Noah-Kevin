package com.allstarz.app.ui.apps

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.abs

/**
 * Full Native AllFinance Banking & Analytics Dashboard:
 * Dashboard (Canvas cashflow chart) | Revenus | Dépenses | Grand Livre (filters + J/S/M/A).
 */
@Composable
fun AllFinanceApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF22C55E)
    var activeTab by remember { mutableStateOf("overview") }
    var periodFilter by remember { mutableStateOf("Tout") }
    var ledgerFilter by remember { mutableStateOf("all") } // all | in | out

    val catalogValue = gameState.songs.sumOf { it.totalStreams } / 50L
    val brandsValue = gameState.ownedBrands.sumOf { it.value }
    val netWorth = gameState.artist.cash + catalogValue + gameState.empire.labelValue + brandsValue

    val revByCat = remember(gameState.finances) {
        gameState.finances.filter { it.amount > 0L }.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }
    }
    val expByCat = remember(gameState.finances) {
        gameState.finances.filter { it.amount < 0L }.groupBy { it.category }.mapValues { e -> e.value.sumOf { abs(it.amount) } }
    }

    val tabs = listOf(
        AppTabItem("overview", "Banque", "wallet"),
        AppTabItem("revenue", "Revenus", "arrow_up"),
        AppTabItem("expense", "Dépenses", "arrow_down"),
        AppTabItem("ledger", "Journal", "newspaper")
    )

    StarzAppChrome(
        title = "AllFinance",
        subtitle = "Patrimoine net : ${Lot1Catalog.formatCurrencyEuro(netWorth)}",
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
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            when (activeTab) {
                "overview" -> {
                    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Solde liquide disponible", color = p.textMuted, fontSize = 11.5.sp)
                            Text(Lot1Catalog.formatCurrencyEuro(gameState.artist.cash), color = p.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Revenus : +${Lot1Catalog.formatCurrencyEuro(gameState.artist.totalRevenue)}", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Dépenses : -${Lot1Catalog.formatCurrencyEuro(gameState.artist.totalExpenses)}", color = p.accentRose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("Catalogue", Lot1Catalog.formatCurrencyEuro(catalogValue), p.accentSky, Modifier.weight(1f))
                        MetricPill("Label & Marques", Lot1Catalog.formatCurrencyEuro(gameState.empire.labelValue + brandsValue), p.accentAmber, Modifier.weight(1f))
                    }

                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Évolution de trésorerie", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            val recent = gameState.finances.take(10).reversed()
                            val values = if (recent.size >= 2) {
                                var running = 0f
                                recent.map { running += it.amount.toFloat(); running }
                            } else listOf(1000f, gameState.artist.cash.toFloat().coerceAtLeast(1500f))
                            StarzLineChart(values, accent)
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Jour", "Semaine", "Mois", "Année", "Tout").forEach { lbl ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = periodFilter == lbl,
                                onClick = { periodFilter = lbl },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(lbl, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val balance = gameState.artist.totalRevenue - gameState.artist.totalExpenses
                    LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(13.dp)) {
                        Text(
                            "Rapport ($periodFilter) · Flux net cumulé : ${if (balance >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(balance)}",
                            color = if (balance >= 0) accent else p.accentRose,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                "revenue" -> {
                    Text("Sources de revenus", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    if (revByCat.isEmpty()) {
                        StarzEmptyState("wallet", "Aucun revenu enregistré", "Sors des singles, joue un concert ou signe un contrat.", accent)
                    } else {
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                            StarzBarChart(
                                revByCat.values.map { it.toFloat() },
                                revByCat.keys.map { it.take(6).uppercase() },
                                accent
                            )
                        }
                        revByCat.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
                            LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(13.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat.replaceFirstChar { it.uppercase() }, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("+${Lot1Catalog.formatCurrencyEuro(sum)}", color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                "expense" -> {
                    Text("Postes de dépenses", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    if (expByCat.isEmpty()) {
                        StarzEmptyState("dollar", "Aucune dépense", "Tes sessions studio, coaching et promos apparaîtront ici.", p.accentRose)
                    } else {
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                            StarzBarChart(
                                expByCat.values.map { it.toFloat() },
                                expByCat.keys.map { it.take(6).uppercase() },
                                p.accentRose
                            )
                        }
                        expByCat.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
                            LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(13.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat.replaceFirstChar { it.uppercase() }, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("-${Lot1Catalog.formatCurrencyEuro(sum)}", color = p.accentRose, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("all" to "Tout", "in" to "Entrées", "out" to "Sorties").forEach { (id, lbl) ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 999.dp,
                                priority = ledgerFilter == id,
                                onClick = { ledgerFilter = id },
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text(lbl, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val entries = gameState.finances.filter {
                        when (ledgerFilter) {
                            "in" -> it.amount >= 0L
                            "out" -> it.amount < 0L
                            else -> true
                        }
                    }
                    if (entries.isEmpty()) {
                        StarzEmptyState("newspaper", "Aucune transaction", "Le grand livre se remplit au fil de ta carrière.", accent)
                    } else {
                        entries.take(50).forEach { f ->
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.label, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Text("S${f.week} · J${f.dayOffset + 1} · ${f.category}", color = p.textMuted, fontSize = 10.sp)
                                    }
                                    Text(
                                        "${if (f.amount >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(f.amount)}",
                                        color = if (f.amount >= 0) accent else p.accentRose,
                                        fontSize = 12.5.sp,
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
}
