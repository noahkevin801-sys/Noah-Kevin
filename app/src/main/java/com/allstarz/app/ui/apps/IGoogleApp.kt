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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog

/**
 * Full Native iGoogle App — Google Search + Knowledge Graph Style.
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
    val bgRoot = Color(0xFF202124)
    val bgPill = Color(0xFF303134)
    val bgCard = Color(0xFF28292D)
    val googleBlue = Color(0xFF8AB4F8)
    val googleGreen = Color(0xFF81C995)
    val borderSubtle = Color.White.copy(alpha = 0.1f)

    var query by remember { mutableStateOf("") }

    val logoWordmark = remember {
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("i") }
            withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("G") }
            withStyle(SpanStyle(color = Color(0xFFEA4335))) { append("o") }
            withStyle(SpanStyle(color = Color(0xFFFBBC05))) { append("o") }
            withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("g") }
            withStyle(SpanStyle(color = Color(0xFF34A853))) { append("l") }
            withStyle(SpanStyle(color = Color(0xFFEA4335))) { append("e") }
        }
    }

    val netWorth = gameState.artist.cash + (gameState.songs.sumOf { it.totalStreams } / 50L) +
        gameState.empire.labelValue + gameState.ownedBrands.sumOf { it.value }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Google Minimalist Top Bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(bgPill)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                StarzIcon("back", Color(0xFFE8EAED), size = 16.dp)
            }
            if (query.isNotBlank()) {
                Text(
                    text = logoWordmark,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { query = "" }
                )
            } else {
                Text(
                    text = if (isOnline) "Recherche Web Live" else "Portail All Starz",
                    color = Color(0xFF9AA0A6),
                    fontSize = 11.5.sp
                )
            }
            InitialsAvatar(gameState.artist.stageName, Color(0xFF4285F4), sizeDp = 32)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (query.isBlank()) {
                Spacer(Modifier.height(22.dp))
                // Centered Multicolored iGoogle Logo
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = logoWordmark,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                }
            }

            // Google Pill Search Bar (Search + Mic)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(bgPill)
                    .border(1.dp, borderSubtle, RoundedCornerShape(999.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StarzIcon("search", Color(0xFF9AA0A6), size = 18.dp)
                Box(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color(0xFFE8EAED), fontSize = 15.sp),
                        cursorBrush = SolidColor(googleBlue),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Rechercher sur iGoogle…", color = Color(0xFF9AA0A6), fontSize = 14.5.sp)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    StarzIcon("close", Color(0xFF9AA0A6), size = 16.dp, modifier = Modifier.clickable { query = "" })
                } else {
                    StarzIcon("mic", googleBlue, size = 18.dp, modifier = Modifier.clickable { query = gameState.artist.stageName })
                }
            }

            if (query.isBlank()) {
                // Quick Google Shortcuts under the pill bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Actualités sur moi" to { onOpenApp("allpress") },
                        "Net Worth" to { onOpenApp("forbes") },
                        "Dates de tournée" to { onOpenChartsSection("allticket") },
                        "Discographie" to { query = gameState.artist.stageName }
                    ).forEach { (label, action) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(bgPill)
                                .border(1.dp, borderSubtle, RoundedCornerShape(999.dp))
                                .clickable(onClick = action)
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(label, color = Color(0xFFE8EAED), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // Knowledge Graph Summary Card on Player Artist
                KnowledgeGraphCard(
                    gameState = gameState,
                    netWorth = netWorth,
                    bgCard = bgCard,
                    googleBlue = googleBlue,
                    borderSubtle = borderSubtle,
                    onOpenCharts = { onOpenChartsSection("charts") },
                    onOpenAlltify = { onOpenApp("alltify") }
                )

                // Trending Headlines from AllPress
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("À découvrir sur le Web", color = Color(0xFF9AA0A6), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    gameState.pressArticles.take(3).forEach { art ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgCard)
                                .clickable { onOpenApp("allpress") }
                                .padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("https://allpress.starz › ${art.category.lowercase()}", color = googleGreen, fontSize = 10.5.sp)
                            Text(art.title, color = googleBlue, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text(art.subtitle, color = Color(0xFFBDC1C6), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                val q = query.trim()
                val matchesPlayer = q.contains(gameState.artist.stageName, true) || gameState.artist.stageName.contains(q, true)
                val songHits = gameState.songs.filter { it.title.contains(q, true) || matchesPlayer }
                val albHits = gameState.projects.filter { it.title.contains(q, true) || matchesPlayer }
                val artistHits = gameState.rivals.filter { it.name.contains(q, true) || it.genreId.contains(q, true) }
                val companyHits = catalogs.appsCatalog.companies.filter { it.name.contains(q, true) }
                val pressHits = gameState.pressArticles.filter { it.title.contains(q, true) || it.body.contains(q, true) }
                val appHits = listOf(
                    "alltify" to "Alltify", "allgram" to "AllGram", "alltok" to "AllTok", "allx" to "AllX",
                    "allbank" to "AllFinance", "allpress" to "AllPress", "allradio" to "AllRadio",
                    "allawards" to "AllAwards", "alldeals" to "AllDeals", "allindustry" to "AllIndustry",
                    "brands" to "Starz Brands", "forbes" to "All Forbes", "snap" to "Snap Starz", "allgpt" to "AllGPT"
                ).filter { it.second.contains(q, true) }

                val totalHits = songHits.size + albHits.size + artistHits.size + companyHits.size + pressHits.size + appHits.size + if (matchesPlayer) 1 else 0
                Text("Environ $totalHits résultat(s) (0,21 secondes)", color = Color(0xFF9AA0A6), fontSize = 11.5.sp)

                if (matchesPlayer) {
                    KnowledgeGraphCard(
                        gameState = gameState,
                        netWorth = netWorth,
                        bgCard = bgCard,
                        googleBlue = googleBlue,
                        borderSubtle = borderSubtle,
                        onOpenCharts = { onOpenChartsSection("charts") },
                        onOpenAlltify = { onOpenApp("alltify") }
                    )
                }

                if (totalHits == 0) {
                    StarzEmptyState("search", "Aucun résultat", "Essayez un nom d'artiste, titre, entreprise ou application.", googleBlue)
                }

                appHits.forEach { (id, lbl) ->
                    GoogleResultRow(
                        url = "https://apps.allstarz.io › $id",
                        title = "$lbl — Application officielle",
                        snippet = "Ouvrir $lbl directement dans l'écosystème All Starz.",
                        googleBlue = googleBlue,
                        googleGreen = googleGreen,
                        bgCard = bgCard,
                        onClick = { onOpenApp(id) }
                    )
                }
                songHits.forEach { s ->
                    GoogleResultRow(
                        url = "https://alltify.starz › titres › ${s.id.take(6)}",
                        title = "${s.title} — ${gameState.artist.stageName}",
                        snippet = "${Lot1Catalog.formatCompactNumber(s.totalStreams)} streams · Qualité ${s.quality}/100 · Écouter sur Alltify.",
                        googleBlue = googleBlue,
                        googleGreen = googleGreen,
                        bgCard = bgCard,
                        onClick = { onOpenApp("alltify") }
                    )
                }
                albHits.forEach { pr ->
                    GoogleResultRow(
                        url = "https://alltify.starz › albums",
                        title = "${pr.title} (${pr.format.uppercase()})",
                        snippet = "${pr.trackIds.size} titres · ${Lot1Catalog.formatCompactNumber(pr.totalStreams)} streams cumulés.",
                        googleBlue = googleBlue,
                        googleGreen = googleGreen,
                        bgCard = bgCard,
                        onClick = { onOpenApp("alltify") }
                    )
                }
                artistHits.forEach { r ->
                    GoogleResultRow(
                        url = "https://allcharts.starz › artistes",
                        title = "${r.name} — Artiste ${r.genreId.uppercase()}",
                        snippet = "Basé à ${r.city} · ${Lot1Catalog.formatCompactNumber(r.monthlyListeners)} auditeurs mensuels.",
                        googleBlue = googleBlue,
                        googleGreen = googleGreen,
                        bgCard = bgCard,
                        onClick = { onOpenChartsSection("charts") }
                    )
                }
                companyHits.forEach { c ->
                    GoogleResultRow(
                        url = "https://allindustry.starz › societes",
                        title = "${c.name} — ${c.type}",
                        snippet = "${c.city} · Valorisation ${Lot1Catalog.formatCompactNumber(c.valuation)} € · ${c.desc}",
                        googleBlue = googleBlue,
                        googleGreen = googleGreen,
                        bgCard = bgCard,
                        onClick = { onOpenApp("allindustry") }
                    )
                }
                pressHits.forEach { a ->
                    GoogleResultRow(
                        url = "https://allpress.starz › ${a.category.lowercase()}",
                        title = a.title,
                        snippet = a.body,
                        googleBlue = googleBlue,
                        googleGreen = googleGreen,
                        bgCard = bgCard,
                        onClick = { onOpenApp("allpress") }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun KnowledgeGraphCard(
    gameState: AllStarzGameState,
    netWorth: Long,
    bgCard: Color,
    googleBlue: Color,
    borderSubtle: Color,
    onOpenCharts: () -> Unit,
    onOpenAlltify: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgCard)
            .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gameState.artist.stageName,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Artiste musical · ${gameState.empire.labelName}",
                    color = Color(0xFF9AA0A6),
                    fontSize = 12.sp
                )
            }
            StarzGeneratedArtwork(
                seed = "kg_${gameState.artist.stageName}",
                title = gameState.artist.stageName,
                subtitle = "Artiste",
                kind = ArtworkKind.PORTRAIT,
                accentHex = "#4285F4",
                widthPx = 180,
                heightPx = 180,
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Valeur nette", color = Color(0xFF9AA0A6), fontSize = 10.5.sp)
                Text(Lot1Catalog.formatCurrencyEuro(netWorth), color = Color(0xFF81C995), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Auditeurs / mois", color = Color(0xFF9AA0A6), fontSize = 10.5.sp)
                Text(Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Meilleur rang", color = Color(0xFF9AA0A6), fontSize = 10.5.sp)
                Text(gameState.artist.bestChartRank.takeIf { it < 900 }?.let { "#$it" } ?: "—", color = googleBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF303134))
                    .clickable(onClick = onOpenAlltify)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Discographie (${gameState.songs.size})", color = googleBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF303134))
                    .clickable(onClick = onOpenCharts)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Voir AllCharts", color = googleBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GoogleResultRow(
    url: String,
    title: String,
    snippet: String,
    googleBlue: Color,
    googleGreen: Color,
    bgCard: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgCard)
            .clickable(onClick = onClick)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(url, color = googleGreen, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(title, color = googleBlue, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (snippet.isNotBlank()) {
            Text(snippet, color = Color(0xFFBDC1C6), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
