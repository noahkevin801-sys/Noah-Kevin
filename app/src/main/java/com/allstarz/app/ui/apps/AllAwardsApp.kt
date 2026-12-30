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
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllAwards App:
 * Cérémonies & Nominations | Vote du Public | Palmarès & Historique.
 */
@Composable
fun AllAwardsApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onEnterAward: (ceremonyId: String, categoryId: String) -> Unit,
    onVoteAward: (ceremonyId: String, categoryId: String, nomineeName: String, isPlayer: Boolean) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFFEAB308)
    var activeTab by remember { mutableStateOf("ceremonies") }
    val ceremonies = catalogs.appsCatalog.awardCeremonies
    val winsCount = gameState.awardWins.count { it.won }
    val tabs = listOf(
        AppTabItem("ceremonies", "Gala", "trophy"),
        AppTabItem("vote", "Votes", "star"),
        AppTabItem("history", "Palmarès", "chart")
    )

    StarzAppChrome(
        title = "AllAwards",
        subtitle = "$winsCount trophée(s) · ${ceremonies.size} cérémonies",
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
                MetricPill("Trophées", "$winsCount", accent, Modifier.weight(1f))
                MetricPill("Votes exprimés", "${gameState.awardVotes.size}", p.accentSky, Modifier.weight(1f))
            }

            when (activeTab) {
                "ceremonies" -> {
                    ceremonies.forEach { awd ->
                        val col = parseHexColor(awd.accent, accent)
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("${awd.shortName} · ${awd.name}", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${awd.date} · ${awd.city} · Prestige ${awd.prestige}", color = p.textMuted, fontSize = 11.sp)
                                if (awd.desc.isNotBlank()) Text(awd.desc, color = p.textSecondary, fontSize = 11.5.sp)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    awd.categories.forEach { cat ->
                                        val won = gameState.awardWins.any { it.ceremonyId == awd.id && it.categoryName == cat.name && it.won }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (won) col.copy(alpha = 0.28f) else p.glassSubtleBg)
                                                .clickable { onEnterAward(awd.id, cat.id) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(if (won) "★ ${cat.name}" else "Participer : ${cat.name}", color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "vote" -> {
                    ceremonies.filter { it.publicVote }.forEach { awd ->
                        val firstCat = awd.categories.firstOrNull() ?: return@forEach
                        val existingVote = gameState.awardVotes.firstOrNull { it.ceremonyId == awd.id && it.categoryId == firstCat.id }
                        val nominees = listOf(gameState.artist.stageName to true) +
                            gameState.rivals.take(2).map { it.name to false }
                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("${awd.shortName} · ${firstCat.name}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                nominees.forEach { (name, isPlayer) ->
                                    val selected = existingVote?.nomineeName == name
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 12.dp,
                                        priority = selected,
                                        onClick = { onVoteAward(awd.id, firstCat.id, name, isPlayer) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(if (isPlayer) "$name (Toi)" else name, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                            Text(if (selected) "VOTÉ" else "VOTER", color = if (selected) accent else p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (gameState.awardWins.isEmpty()) {
                        StarzEmptyState("trophy", "Aucun palmarès", "Présente ta musique aux cérémonies pour tenter un trophée.", accent)
                    } else {
                        gameState.awardWins.forEach { rec ->
                            LiquidGlassSubtleCard(cornerRadius = 15.dp, priority = rec.won, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.ceremonyName} · ${rec.year}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(rec.categoryName, color = p.textMuted, fontSize = 11.sp)
                                    }
                                    Text(if (rec.won) "GAGNÉ" else "NOMMÉ", color = if (rec.won) accent else p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
