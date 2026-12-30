package com.allstarz.app.ui.apps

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
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog

/**
 * Full Native All Forbes Economic Ranking App (linked live to AllFinance, catalog, label & brands).
 */
@Composable
fun AllForbesApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFFD97706)
    var activeTab by remember { mutableStateOf("ranking") }

    val catalogVal = gameState.songs.sumOf { it.totalStreams } / 50L
    val brandsVal = gameState.ownedBrands.sumOf { it.value }
    val playerNetWorth = gameState.artist.cash + catalogVal + gameState.empire.labelValue + brandsVal

    val ranked = remember(catalogs.appsCatalog.forbesPeople, playerNetWorth, gameState.artist.stageName) {
        val entries = catalogs.appsCatalog.forbesPeople.map {
            Triple(it.name, "${it.role} · ${it.trend}", it.netWorth to false)
        } + Triple(gameState.artist.stageName, "Artiste (Toi) · Rev. ${Lot1Catalog.formatCompactNumber(gameState.artist.totalRevenue)} €", playerNetWorth to true)
        entries.sortedByDescending { it.third.first }
    }

    val tabs = listOf(
        AppTabItem("ranking", "Classement", "chart"),
        AppTabItem("profile", "Patrimoine", "wallet"),
        AppTabItem("articles", "Analyses", "newspaper")
    )

    StarzAppChrome(
        title = "All Forbes",
        subtitle = "Patrimoine net : ${Lot1Catalog.formatCurrencyEuro(playerNetWorth)}",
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
            when (activeTab) {
                "ranking" -> {
                    val myRank = ranked.indexOfFirst { it.third.second } + 1
                    LiquidGlassCard(cornerRadius = 22.dp, highlighted = true, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Rang économique #$myRank · ${gameState.artist.stageName}", color = p.textMuted, fontSize = 11.5.sp)
                            Text(Lot1Catalog.formatCurrencyEuro(playerNetWorth), color = accent, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    ranked.forEachIndexed { idx, entry ->
                        val isMe = entry.third.second
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, priority = isMe, contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${idx + 1} · ${entry.first}${if (isMe) " ★" else ""}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(entry.second, color = p.textMuted, fontSize = 10.5.sp)
                                }
                                Text(Lot1Catalog.formatCompactNumber(entry.third.first) + " €", color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                "profile" -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Décomposition de ton empire", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            StarzBarChart(
                                listOf(
                                    gameState.artist.cash.toFloat().coerceAtLeast(1f),
                                    catalogVal.toFloat().coerceAtLeast(1f),
                                    gameState.empire.labelValue.toFloat().coerceAtLeast(1f),
                                    brandsVal.toFloat().coerceAtLeast(1f)
                                ),
                                listOf("Cash", "Catalogue", "Label", "Marques"),
                                accent
                            )
                        }
                    }
                    MetricPill("Trésorerie liquide", Lot1Catalog.formatCurrencyEuro(gameState.artist.cash), p.accentEmerald, Modifier.fillMaxWidth())
                    MetricPill("Valorisation catalogue (${gameState.songs.size} titres)", Lot1Catalog.formatCurrencyEuro(catalogVal), p.accentSky, Modifier.fillMaxWidth())
                    MetricPill("Valeur Label (${gameState.empire.labelName})", Lot1Catalog.formatCurrencyEuro(gameState.empire.labelValue), accent, Modifier.fillMaxWidth())
                    MetricPill("Marques possédées (${gameState.ownedBrands.size})", Lot1Catalog.formatCurrencyEuro(brandsVal), p.accentRose, Modifier.fillMaxWidth())
                }

                else -> {
                    catalogs.appsCatalog.forbesArticles.forEach { art ->
                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${art.tag} · ${art.title}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(art.summary, color = p.textSecondary, fontSize = 12.sp)
                                if (art.body.isNotBlank()) Text(art.body, color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
