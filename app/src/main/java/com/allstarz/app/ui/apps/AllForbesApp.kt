package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.allstarz.app.ui.lot1.Lot1Catalog

/**
 * Full Native AllForbes App — Forbes Magazine & Fortune Wealth List Prestige Editorial UI.
 */
@Composable
fun AllForbesApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit
) {
    val bgRoot = Color(0xFF070709)
    val bgCard = Color(0xFF121216)
    val bgElevated = Color(0xFF1A1A20)
    val forbesGold = Color(0xFFD4AF37)
    val borderSubtle = Color.White.copy(alpha = 0.09f)

    var activeTab by remember { mutableStateOf("ranking") } // ranking | profile | articles

    val catalogVal = gameState.songs.sumOf { it.totalStreams } / 50L
    val brandsVal = gameState.ownedBrands.sumOf { it.value }
    val playerNetWorth = gameState.artist.cash + catalogVal + gameState.empire.labelValue + brandsVal

    val ranked = remember(catalogs.appsCatalog.forbesPeople, playerNetWorth, gameState.artist.stageName) {
        val entries = catalogs.appsCatalog.forbesPeople.map {
            Triple(it.name, "${it.role} · ${it.trend}", it.netWorth to false)
        } + Triple(
            gameState.artist.stageName,
            "Artiste & Fondateur · Revenus ${Lot1Catalog.formatCompactNumber(gameState.artist.totalRevenue)} €",
            playerNetWorth to true
        )
        entries.sortedByDescending { it.third.first }
    }
    val myRank = ranked.indexOfFirst { it.third.second } + 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Editorial Serif Forbes Masthead
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(bgElevated)
                            .border(1.dp, borderSubtle, CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("back", Color.White, size = 16.dp)
                    }
                    Text(
                        text = "AllForbes",
                        color = Color.White,
                        fontFamily = FontFamily.Serif,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "WORLD BILLIONAIRES",
                    color = forbesGold,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(forbesGold.copy(alpha = 0.45f))
            )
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
            when (activeTab) {
                "ranking" -> {
                    // Giant Gold Net Worth Hero Section
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1F1A10), Color(0xFF111115))
                                )
                            )
                            .border(1.2.dp, forbesGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ESTIMATION DE LA VALEUR NETTE",
                                    color = Color(0xFFD6CEB2),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(forbesGold)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text("RANG #$myRank", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Text(
                                text = Lot1Catalog.formatCurrencyEuro(playerNetWorth),
                                color = forbesGold,
                                fontFamily = FontFamily.Serif,
                                fontSize = 33.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${gameState.artist.stageName} · Cash + Catalogue + Label + Marques" + if (isOnline) " · Synchro" else "",
                                color = Color(0xFF9E9EAB),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Magazine Cover Highlight
                    val leadArticle = catalogs.appsCatalog.forbesArticles.firstOrNull()
                    if (leadArticle != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                .clickable { activeTab = "articles" }
                                .padding(15.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "À LA UNE · ${leadArticle.tag.uppercase()}",
                                    color = forbesGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = leadArticle.title,
                                    color = Color.White,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = leadArticle.summary,
                                    color = Color(0xFFB5B5C2),
                                    fontSize = 12.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Top Paid Artists Numbered List
                    Text(
                        text = "Top Artistes & Moguls les mieux payés",
                        color = Color.White,
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    ranked.forEachIndexed { idx, entry ->
                        val isMe = entry.third.second
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (isMe) Color(0xFF1E1A11) else bgCard)
                                .border(1.dp, if (isMe) forbesGold.copy(alpha = 0.6f) else borderSubtle, RoundedCornerShape(15.dp))
                                .padding(13.dp),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                color = if (idx < 3 || isMe) forbesGold else Color(0xFF8E8E98),
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.widthIn(min = 30.dp)
                            )
                            InitialsAvatar(
                                name = entry.first,
                                color = if (isMe) forbesGold else Color(0xFF475569),
                                sizeDp = 40
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.first + if (isMe) " (Toi)" else "",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.second,
                                    color = Color(0xFF9A9AA6),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${Lot1Catalog.formatCompactNumber(entry.third.first)} €",
                                color = forbesGold,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                "profile" -> {
                    Text(
                        text = "Architecture de ton empire",
                        color = Color.White,
                        fontFamily = FontFamily.Serif,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgCard)
                            .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        StarzBarChart(
                            listOf(
                                gameState.artist.cash.toFloat().coerceAtLeast(1f),
                                catalogVal.toFloat().coerceAtLeast(1f),
                                gameState.empire.labelValue.toFloat().coerceAtLeast(1f),
                                brandsVal.toFloat().coerceAtLeast(1f)
                            ),
                            listOf("Cash", "Catalogue", "Label", "Marques"),
                            forbesGold
                        )
                    }
                    MetricPill("Trésorerie liquide", Lot1Catalog.formatCurrencyEuro(gameState.artist.cash), Color(0xFF10B981), Modifier.fillMaxWidth())
                    MetricPill("Valorisation catalogue (${gameState.songs.size} titres)", Lot1Catalog.formatCurrencyEuro(catalogVal), Color(0xFF38BDF8), Modifier.fillMaxWidth())
                    MetricPill("Valeur Label (${gameState.empire.labelName})", Lot1Catalog.formatCurrencyEuro(gameState.empire.labelValue), forbesGold, Modifier.fillMaxWidth())
                    MetricPill("Marques possédées (${gameState.ownedBrands.size})", Lot1Catalog.formatCurrencyEuro(brandsVal), Color(0xFFF43F5E), Modifier.fillMaxWidth())
                }

                else -> {
                    Text(
                        text = "Dossiers & Analyses économiques",
                        color = Color.White,
                        fontFamily = FontFamily.Serif,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    catalogs.appsCatalog.forbesArticles.forEach { art ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(art.tag.uppercase(), color = forbesGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text(art.title, color = Color.White, fontFamily = FontFamily.Serif, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(art.summary, color = Color(0xFFD4D4DE), fontSize = 12.5.sp)
                            if (art.body.isNotBlank()) {
                                Text(art.body, color = Color(0xFF94A3B8), fontSize = 12.sp)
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
                .background(Color(0xFF0C0C0F))
                .border(1.dp, borderSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("ranking", "Classement", "chart"),
                Triple("profile", "Patrimoine", "wallet"),
                Triple("articles", "Analyses", "newspaper")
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
                    StarzIcon(icon, if (active) forbesGold else Color(0xFF7D8596), size = 19.dp)
                    Text(lbl, color = if (active) Color.White else Color(0xFF7D8596), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
