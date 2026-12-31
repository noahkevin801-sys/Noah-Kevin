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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog

/**
 * Full Standalone Native AllIndustry App — LinkedIn Professional Network UI.
 */
@Composable
fun AllIndustryApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onAcceptJob: (String) -> Unit
) {
    val bgRoot = Color(0xFF000000)
    val bgCard = Color(0xFF1B1F23)
    val searchBg = Color(0xFF38434F)
    val linkedinBlue = Color(0xFF70B5F9)
    val linkedinAccent = Color(0xFF0A66C2)
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    var activeTab by remember { mutableStateOf("companies") } // companies | pros | market | jobs
    var search by remember { mutableStateOf("") }
    val connectedPros = remember { mutableStateMapOf<String, Boolean>() }
    val followedCompanies = remember { mutableStateMapOf<String, Boolean>() }
    val congratulatedPros = remember { mutableStateMapOf<String, Boolean>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Authentic LinkedIn Mobile Header (Avatar + Pill Search Bar + Back)
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(bgCard)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(gameState.artist.stageName, linkedinAccent, sizeDp = 34)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(searchBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                StarzIcon("search", Color(0xFFC4CFD9), size = 15.dp)
                Box(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(linkedinBlue),
                        decorationBox = { inner ->
                            if (search.isEmpty()) Text("Rechercher sur AllIndustry…", color = Color(0xFFC4CFD9), fontSize = 12.5.sp)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (search.isNotEmpty()) {
                    StarzIcon("close", Color(0xFFC4CFD9), size = 14.dp, modifier = Modifier.clickable { search = "" })
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2B3137))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                StarzIcon("back", Color.White, size = 16.dp)
            }
        }

        // Scrollable Feed & Directory
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LinkedIn Professional Profile Hero Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgCard)
                    .border(1.dp, borderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A66C2), Color(0xFF1E3A5F), Color(0xFF0F172A))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.offset(y = (-24).dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(bgCard)
                                .padding(3.dp)
                        ) {
                            InitialsAvatar(gameState.artist.stageName, linkedinAccent, sizeDp = 56)
                        }
                    }
                    Row(
                        modifier = Modifier.offset(y = (-16).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = gameState.artist.stageName,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        StarzVerifiedBadge(linkedinBlue, sizeDp = 15)
                    }
                    Text(
                        text = "Artiste • Producteur • Fondateur de ${gameState.empire.labelName}",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.5.sp,
                        modifier = Modifier.offset(y = (-14).dp)
                    )
                    Text(
                        text = "${catalogs.appsCatalog.pros.size * 18 + gameState.artist.fans / 120 + connectedPros.size} relations · ${if (isOnline) "Réseau Synchro" else "Réseau Local"}",
                        color = linkedinBlue,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.offset(y = (-10).dp)
                    )
                }
            }

            when (activeTab) {
                "companies" -> {
                    catalogs.appsCatalog.companies
                        .filter { search.isBlank() || it.name.contains(search, true) || it.type.contains(search, true) }
                        .forEach { co ->
                            val isFollowed = followedCompanies[co.name] == true
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bgCard)
                                    .padding(15.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF28313A)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon("building", linkedinBlue, size = 21.dp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(co.name, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                            if (co.verified) StarzVerifiedBadge(linkedinBlue, sizeDp = 13)
                                        }
                                        Text("${co.type} · ${co.city} · ${co.employees} employés", color = Color(0xFF9EA8B3), fontSize = 11.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .border(1.dp, linkedinBlue, RoundedCornerShape(999.dp))
                                            .background(if (isFollowed) linkedinBlue.copy(alpha = 0.16f) else Color.Transparent)
                                            .clickable { followedCompanies[co.name] = !isFollowed }
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(if (isFollowed) "Suivi ✓" else "+ Suivre", color = linkedinBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (co.desc.isNotBlank()) {
                                    Text(co.desc, color = Color(0xFFD5DCE3), fontSize = 12.5.sp)
                                }
                                Text(
                                    text = "Valorisation estimée : ${Lot1Catalog.formatCompactNumber(co.valuation)} €",
                                    color = Color(0xFF10B981),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                    // Label Distribution Offers
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bgCard)
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Annonces de Labels & A&R", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        catalogs.appsCatalog.labelOffers.forEach { lb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF23282E))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lb.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Text("Avance ${Lot1Catalog.formatCurrencyEuro(lb.advance)} · Royalties ${lb.royaltyPct}%", color = linkedinBlue, fontSize = 11.sp)
                                }
                                Text("Min ${Lot1Catalog.formatCompactNumber(lb.minFans)} fans", color = Color(0xFF9EA8B3), fontSize = 10.5.sp)
                            }
                        }
                    }
                }

                "pros" -> {
                    catalogs.appsCatalog.pros
                        .filter { search.isBlank() || it.name.contains(search, true) || it.role.contains(search, true) }
                        .forEach { pr ->
                            val isConnected = connectedPros[pr.name] == true
                            val isCongrat = congratulatedPros[pr.name] == true
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bgCard)
                                    .padding(15.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                    InitialsAvatar(pr.name, linkedinAccent, sizeDp = 46)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pr.name, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("${pr.role} chez ${pr.company}", color = linkedinBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${pr.city} · ${pr.exp}", color = Color(0xFF9EA8B3), fontSize = 11.sp)
                                    }
                                }
                                if (pr.bio.isNotBlank()) {
                                    Text(pr.bio, color = Color(0xFFD5DCE3), fontSize = 12.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (isConnected) linkedinBlue.copy(alpha = 0.2f) else linkedinBlue)
                                            .clickable { connectedPros[pr.name] = !isConnected }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isConnected) "Connecté ✓" else "Se connecter",
                                            color = if (isConnected) linkedinBlue else Color.Black,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .border(1.dp, Color(0xFF64748B), RoundedCornerShape(999.dp))
                                            .clickable { congratulatedPros[pr.name] = !isCongrat }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isCongrat) "Félicité 👏" else "Féliciter",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                }

                "market" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bgCard)
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Tendances de l'industrie par genre", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        val genres = gameState.empire.marketGenres
                        if (genres.isEmpty()) {
                            StarzEmptyState("trending", "Données en calcul", "Avance d'une semaine pour actualiser le baromètre.", linkedinBlue)
                        } else {
                            StarzBarChart(
                                genres.take(6).map { it.share.toFloat() },
                                genres.take(6).map { it.name.take(5) },
                                linkedinBlue
                            )
                            genres.forEach { g ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF23282E))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${g.name} (${g.status})", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${g.share}%  ${if (g.trend >= 0) "+${g.trend}" else g.trend}%",
                                        color = if (g.trend >= 0) Color(0xFF10B981) else Color(0xFFF43F5E),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    catalogs.appsCatalog.jobs
                        .filter { search.isBlank() || it.title.contains(search, true) || it.company.contains(search, true) }
                        .forEach { job ->
                            val done = job.id in gameState.completedJobIds
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bgCard)
                                    .padding(15.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(job.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("${job.company} · ${job.location}", color = linkedinBlue, fontSize = 12.sp)
                                    }
                                    Text(
                                        text = if (done) "VALIDÉ ✓" else "+${Lot1Catalog.formatCurrencyEuro(job.budget)}",
                                        color = if (done) Color(0xFF10B981) else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                if (job.desc.isNotBlank()) {
                                    Text(job.desc, color = Color(0xFFD5DCE3), fontSize = 12.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (done) Color(0xFF10B981).copy(alpha = 0.2f) else linkedinBlue)
                                        .clickable(enabled = !done) { onAcceptJob(job.id) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (done) "Mission accomplie" else "Contacter & Accepter la mission",
                                        color = if (done) Color(0xFF10B981) else Color.Black,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // LinkedIn Bottom Nav Bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(bgCard)
                .border(1.dp, borderSubtle)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("companies", "Sociétés", "building"),
                Triple("pros", "Réseau", "users"),
                Triple("market", "Marché", "trending"),
                Triple("jobs", "Missions", "briefcase")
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
                    StarzIcon(icon, if (active) Color.White else Color(0xFF8C96A0), size = 19.dp)
                    Text(lbl, color = if (active) Color.White else Color(0xFF8C96A0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
