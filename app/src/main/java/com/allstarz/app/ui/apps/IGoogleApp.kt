package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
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
 * NEW Full Native iGoogle Global Cross-App Search Portal.
 * Searches across artists, songs, albums, companies, press articles, events & all 17 apps.
 */
@Composable
fun IGoogleApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onOpenApp: (appId: String) -> Unit,
    onOpenChartsSection: (section: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF3B82F6)
    var query by remember { mutableStateOf("") }

    StarzAppChrome(
        title = "iGoogle",
        subtitle = "Recherche globale dans tout l'univers All Starz",
        accentColor = accent,
        isOnline = isOnline,
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppSearchField(query, { query = it }, "Rechercher artiste, single, album, app, presse…")

            if (query.isBlank()) {
                // Live widgets
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("Trésorerie", Lot1Catalog.formatCurrencyEuro(gameState.artist.cash), p.accentEmerald, Modifier.weight(1f))
                    MetricPill("Best Chart", gameState.artist.bestChartRank.takeIf { it < 900 }?.let { "#$it" } ?: "—", p.accentAmber, Modifier.weight(1f))
                }

                Text("Raccourcis rapides", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                val shortcuts = listOf(
                    Triple("AllCharts", "Classements", "charts_nav"),
                    Triple("AllTicket", "Tournées", "ticket_nav"),
                    Triple("All Stage", "Scènes 3D", "stage_nav"),
                    Triple("Alltify", "Streaming", "alltify"),
                    Triple("AllPress", "Actualités", "allpress"),
                    Triple("AllDeals", "Contrats", "alldeals")
                )
                shortcuts.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, sub, target) ->
                            LiquidGlassCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                onClick = {
                                    when (target) {
                                        "charts_nav" -> onOpenChartsSection("charts")
                                        "ticket_nav" -> onOpenChartsSection("allticket")
                                        "stage_nav" -> onOpenChartsSection("allstage")
                                        else -> onOpenApp(target)
                                    }
                                },
                                contentPadding = PaddingValues(13.dp)
                            ) {
                                Column {
                                    Text(label, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(sub, color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Text("À la une AllPress", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                gameState.pressArticles.take(3).forEach { art ->
                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 15.dp,
                        onClick = { onOpenApp("allpress") },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text("${art.category} · ${art.title}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                val q = query.trim()
                val songHits = gameState.songs.filter { it.title.contains(q, true) }
                val albHits = gameState.projects.filter { it.title.contains(q, true) }
                val artistHits = gameState.rivals.filter { it.name.contains(q, true) || it.genreId.contains(q, true) }
                val companyHits = catalogs.appsCatalog.companies.filter { it.name.contains(q, true) }
                val pressHits = gameState.pressArticles.filter { it.title.contains(q, true) || it.body.contains(q, true) }
                val appHits = listOf(
                    "alltify" to "Alltify", "allgram" to "AllGram", "alltok" to "AllTok", "allx" to "AllX",
                    "allbank" to "AllFinance", "allpress" to "AllPress", "allradio" to "AllRadio",
                    "allawards" to "AllAwards", "alldeals" to "AllDeals", "allindustry" to "AllIndustry",
                    "brands" to "Starz Brands", "forbes" to "All Forbes", "snap" to "Snap Starz", "allgpt" to "AllGPT"
                ).filter { it.second.contains(q, true) }

                val totalHits = songHits.size + albHits.size + artistHits.size + companyHits.size + pressHits.size + appHits.size
                Text("$totalHits résultat(s) pour \"$q\"", color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)

                if (totalHits == 0) {
                    StarzEmptyState("search", "Aucun résultat", "Essayez un nom d'artiste, titre, entreprise ou application.", accent)
                }

                appHits.forEach { (id, lbl) ->
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 15.dp,
                        onClick = { onOpenApp(id) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text("APP · $lbl", color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                songHits.forEach { s ->
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp, onClick = { onOpenApp("alltify") }, contentPadding = PaddingValues(12.dp)) {
                        Text("TITRE · ${s.title} (${s.quality}/100)", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                albHits.forEach { pr ->
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp, onClick = { onOpenApp("alltify") }, contentPadding = PaddingValues(12.dp)) {
                        Text("ALBUM · ${pr.title} (${pr.trackIds.size} titres)", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                artistHits.forEach { r ->
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp, onClick = { onOpenChartsSection("charts") }, contentPadding = PaddingValues(12.dp)) {
                        Text("ARTISTE · ${r.name} (${r.city} · ${r.genreId})", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                companyHits.forEach { c ->
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp, onClick = { onOpenApp("allindustry") }, contentPadding = PaddingValues(12.dp)) {
                        Text("ENTREPRISE · ${c.name} (${c.type})", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                pressHits.forEach { a ->
                    LiquidGlassSubtleCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp, onClick = { onOpenApp("allpress") }, contentPadding = PaddingValues(12.dp)) {
                        Text("PRESSE · ${a.title}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
