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
 * Full Standalone Native AllIndustry App:
 * Entreprises | Labels & Pros | Marché & Tendances | Missions.
 */
@Composable
fun AllIndustryApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onAcceptJob: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF06B6D4)
    var activeTab by remember { mutableStateOf("companies") }
    var search by remember { mutableStateOf("") }

    val tabs = listOf(
        AppTabItem("companies", "Sociétés", "building"),
        AppTabItem("pros", "Pros", "users"),
        AppTabItem("market", "Marché", "trending"),
        AppTabItem("jobs", "Missions", "briefcase")
    )

    StarzAppChrome(
        title = "AllIndustry",
        subtitle = "Réseau pro, labels & tendances du marché",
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
                "companies" -> {
                    AppSearchField(search, { search = it }, "Rechercher une entreprise ou label…")
                    catalogs.appsCatalog.companies.filter { search.isBlank() || it.name.contains(search, true) }.forEach { co ->
                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(co.name + if (co.verified) " ✓" else "", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(Lot1Catalog.formatCompactNumber(co.valuation) + " €", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("${co.type} · ${co.city} · ${co.employees} pers.", color = p.textMuted, fontSize = 10.5.sp)
                                if (co.desc.isNotBlank()) Text(co.desc, color = p.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    Text("Offres de labels", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    catalogs.appsCatalog.labelOffers.forEach { lb ->
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                            Column {
                                Text("${lb.name} · Avance ${Lot1Catalog.formatCurrencyEuro(lb.advance)}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Royalties ${lb.royaltyPct}% · Min ${Lot1Catalog.formatCompactNumber(lb.minFans)} fans", color = p.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }

                "pros" -> {
                    catalogs.appsCatalog.pros.forEach { pr ->
                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InitialsAvatar(pr.name, accent, 42)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(pr.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${pr.role} · ${pr.company}", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("${pr.city} · ${pr.exp}", color = p.textMuted, fontSize = 10.5.sp)
                                    if (pr.bio.isNotBlank()) Text(pr.bio, color = p.textSecondary, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                "market" -> {
                    Text("Parts de marché par genre", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    val genres = gameState.empire.marketGenres
                    if (genres.isEmpty()) {
                        StarzEmptyState("trending", "Données en calcul", "Avance d'une semaine pour actualiser le baromètre.", accent)
                    } else {
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                            StarzBarChart(
                                genres.take(6).map { it.share.toFloat() },
                                genres.take(6).map { it.name.take(5) },
                                accent
                            )
                        }
                        genres.forEach { g ->
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${g.name} (${g.status})", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${g.share}%  ${if (g.trend >= 0) "+${g.trend}" else g.trend}%", color = if (g.trend >= 0) p.accentEmerald else p.accentRose, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    catalogs.appsCatalog.jobs.forEach { job ->
                        val done = job.id in gameState.completedJobIds
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 17.dp,
                            highlighted = done,
                            onClick = { if (!done) onAcceptJob(job.id) },
                            contentPadding = PaddingValues(13.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${job.company} · ${job.location}", color = p.textMuted, fontSize = 11.sp)
                                    if (job.desc.isNotBlank()) Text(job.desc, color = p.textSecondary, fontSize = 11.5.sp)
                                }
                                Text(
                                    if (done) "VALIDÉ" else "+${Lot1Catalog.formatCurrencyEuro(job.budget)}",
                                    color = if (done) p.accentEmerald else accent,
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
