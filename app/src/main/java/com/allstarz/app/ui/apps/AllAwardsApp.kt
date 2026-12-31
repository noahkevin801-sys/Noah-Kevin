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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllAwards App — Grammy Awards Official Black & Champagne Gold Gala UI.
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
    val bgRoot = Color(0xFF070709)
    val bgCard = Color(0xFF131318)
    val bgElevated = Color(0xFF1C1C23)
    val gold = Color(0xFFD4AF37)
    val goldLight = Color(0xFFFDE68A)
    val borderGold = gold.copy(alpha = 0.35f)

    var activeTab by remember { mutableStateOf("nominations") } // trophies | nominations | history
    val ceremonies = catalogs.appsCatalog.awardCeremonies
    val wins = gameState.awardWins.filter { it.won }
    val daysToGala = ((52 - (gameState.artist.weeksActive % 52)).coerceAtLeast(1) * 7)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Black & Gold Gala Header
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(bgElevated)
                        .border(1.dp, borderGold, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("back", goldLight, size = 16.dp)
                }
                Column {
                    Text(
                        text = "ALLAWARDS",
                        color = gold,
                        fontFamily = FontFamily.Serif,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "${wins.size} trophée(s) · ${ceremonies.size} académies" + if (isOnline) " · Live" else "",
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(gold.copy(alpha = 0.16f))
                    .border(1.dp, borderGold, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("J-$daysToGala", color = goldLight, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Annual Gala Prestige Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF231C0E), Color(0xFF141118), Color(0xFF0B0B0E))
                        )
                    )
                    .border(1.2.dp, gold.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(gold.copy(alpha = 0.18f))
                            .border(1.5.dp, gold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("trophy", gold, size = 28.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "GALA OFFICIEL DE LA MUSIQUE",
                            color = gold,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "All Starz Music Awards",
                            color = Color.White,
                            fontFamily = FontFamily.Serif,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${wins.size} Victoire(s) · ${gameState.awardVotes.size} Vote(s) du public",
                            color = Color(0xFFD4D4DE),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            when (activeTab) {
                "trophies" -> {
                    if (wins.isEmpty()) {
                        StarzEmptyState("trophy", "Vitrine de trophées vide", "Soumets tes albums et singles aux académies dans Nominations.", gold)
                    } else {
                        wins.forEach { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF211B0F), bgCard)
                                        )
                                    )
                                    .border(1.dp, borderGold, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(gold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("trophy", gold, size = 24.dp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.ceremonyName, color = goldLight, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Text(rec.categoryName, color = Color.White, fontFamily = FontFamily.Serif, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("Édition ${rec.year}", color = Color(0xFFA1A1AA), fontSize = 11.sp)
                                }
                                Text("LAURÉAT ★", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                "nominations" -> {
                    ceremonies.forEach { awd ->
                        val col = parseHexColor(awd.accent, gold)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bgCard)
                                .border(1.dp, borderGold, RoundedCornerShape(18.dp))
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(awd.shortName.uppercase(), color = col, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                                    Text(awd.name, color = Color.White, fontFamily = FontFamily.Serif, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Text("${awd.city} · ${awd.date} · Prestige ${awd.prestige}", color = Color(0xFFA1A1AA), fontSize = 11.sp)
                                }
                            }
                            if (awd.desc.isNotBlank()) {
                                Text(awd.desc, color = Color(0xFFD4D4DE), fontSize = 12.sp)
                            }

                            // Category submission chips
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                awd.categories.forEach { cat ->
                                    val won = gameState.awardWins.any { it.ceremonyId == awd.id && it.categoryName == cat.name && it.won }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (won) gold else bgElevated)
                                            .border(1.dp, borderGold, RoundedCornerShape(10.dp))
                                            .clickable { onEnterAward(awd.id, cat.id) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (won) "★ ${cat.name}" else "Assister · ${cat.name}",
                                            color = if (won) Color.Black else goldLight,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Public Voting Card when enabled
                            val firstCat = awd.categories.firstOrNull()
                            if (awd.publicVote && firstCat != null) {
                                val existingVote = gameState.awardVotes.firstOrNull { it.ceremonyId == awd.id && it.categoryId == firstCat.id }
                                val nominees = listOf(gameState.artist.stageName to true) + gameState.rivals.take(2).map { it.name to false }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgElevated)
                                        .padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("VOTE DU PUBLIC · ${firstCat.name.uppercase()}", color = gold, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                    nominees.forEach { (name, isPlayer) ->
                                        val selected = existingVote?.nomineeName == name
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) gold.copy(alpha = 0.2f) else bgCard)
                                                .clickable { onVoteAward(awd.id, firstCat.id, name, isPlayer) }
                                                .padding(horizontal = 11.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(if (isPlayer) "$name (Toi)" else name, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(if (selected) "VOTÉ ✓" else "VOTER", color = if (selected) gold else Color(0xFFA1A1AA), fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (gameState.awardWins.isEmpty()) {
                        StarzEmptyState("chart", "Aucun palmarès enregistré", "Participe aux cérémonies pour inscrire ton nom au palmarès.", gold)
                    } else {
                        gameState.awardWins.forEach { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgCard)
                                    .border(1.dp, if (rec.won) borderGold else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                    .padding(13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.ceremonyName} · ${rec.year}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(rec.categoryName, color = Color(0xFFA1A1AA), fontSize = 11.5.sp)
                                }
                                Text(
                                    text = if (rec.won) "GAGNÉ ★" else "NOMMÉ",
                                    color = if (rec.won) gold else Color(0xFFD4D4DE),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Bottom Gold Tabs
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(Color(0xFF0D0D11))
                .border(1.dp, borderGold.copy(alpha = 0.25f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("trophies", "Mes Trophées", "trophy"),
                Triple("nominations", "Nominations", "star"),
                Triple("history", "Palmarès", "chart")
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
                    StarzIcon(icon, if (active) gold else Color(0xFF8E8E98), size = 19.dp)
                    Text(lbl, color = if (active) goldLight else Color(0xFF8E8E98), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
