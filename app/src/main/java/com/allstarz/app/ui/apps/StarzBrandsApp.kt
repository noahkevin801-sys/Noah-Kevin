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
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native Starz Brands App — Shopify Collabs Creator Marketplace UI.
 */
@Composable
fun StarzBrandsApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSignBrand: (String) -> Unit,
    onCreateOwnedBrand: (name: String, sector: String, tagline: String) -> Unit,
    onAddBrandCollection: (brandId: String, collectionName: String) -> Unit,
    onLaunchBrandCampaign: (brandName: String, channel: String, cost: Long) -> Unit
) {
    val bgRoot = Color(0xFF0E1016)
    val bgCard = Color(0xFF161A24)
    val bgElevated = Color(0xFF1E2330)
    val shopifyGreen = Color(0xFF00A47C)
    val roseAccent = Color(0xFFF43F5E)
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    var activeTab by remember { mutableStateOf("partners") } // partners | owned | campaigns | reports
    var sectorFilter by remember { mutableStateOf("Tous") }
    var newBrandName by remember { mutableStateOf("") }
    var newBrandSector by remember { mutableStateOf("Mode") }
    var newBrandTagline by remember { mutableStateOf("") }
    var collectionDraft by remember { mutableStateOf("") }

    val sectors = listOf("Tous", "Mode", "Luxe", "Beauté", "Technologie", "Sport")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Creator Marketplace Header
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(bgElevated)
                        .border(1.dp, borderSubtle, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("back", Color.White, size = 16.dp)
                }
                Column {
                    Text(
                        text = "Starz Brands",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Creator Marketplace · ${gameState.signedBrandIds.size} collabs" + if (isOnline) " · Synchro" else "",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(shopifyGreen.copy(alpha = 0.16f))
                    .border(1.dp, shopifyGreen.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("${gameState.ownedBrands.size} marque(s)", color = shopifyGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                "partners" -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        sectors.forEach { s ->
                            val selected = sectorFilter == s
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) shopifyGreen else bgCard)
                                    .border(1.dp, if (selected) shopifyGreen else borderSubtle, RoundedCornerShape(999.dp))
                                    .clickable { sectorFilter = s }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(s, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // 2-Column Creator Marketplace Campaign Grid
                    val filteredBrands = catalogs.appsCatalog.brands.filter { sectorFilter == "Tous" || it.sector == sectorFilter }
                    filteredBrands.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { b ->
                                val signed = b.id in gameState.signedBrandIds
                                val brandAccent = parseHexColor(b.accent, roseAccent)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(bgCard)
                                        .border(
                                            1.dp,
                                            if (signed) shopifyGreen.copy(alpha = 0.65f) else borderSubtle,
                                            RoundedCornerShape(18.dp)
                                        )
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Brand Banner Emblem
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(brandAccent, brandAccent.copy(alpha = 0.45f), Color(0xFF10131C))
                                                )
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = b.sector.uppercase(),
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.align(Alignment.TopStart)
                                        )
                                        Text(
                                            text = b.code,
                                            color = Color.White,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.align(Alignment.BottomStart)
                                        )
                                    }

                                    Text(
                                        text = b.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = b.positioning,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "+${Lot1Catalog.formatCurrencyEuro(b.budget)}",
                                            color = shopifyGreen,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "Min ${b.minFame}",
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (signed) shopifyGreen.copy(alpha = 0.18f) else shopifyGreen)
                                            .clickable(enabled = !signed) { onSignBrand(b.id) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (signed) "Accepté ✓" else "Postuler",
                                            color = if (signed) shopifyGreen else Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                "owned" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgCard)
                            .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text("Créer ma marque créateur (2 500 €)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgElevated)
                                .padding(11.dp)
                        ) {
                            BasicTextField(
                                value = newBrandName,
                                onValueChange = { newBrandName = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                cursorBrush = SolidColor(shopifyGreen),
                                decorationBox = { inner ->
                                    if (newBrandName.isEmpty()) Text("Nom de la marque (ex: Nova Studio)…", color = Color(0xFF64748B), fontSize = 12.sp)
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Mode", "Beauté", "Luxe", "Audio", "Sport").forEach { sec ->
                                val selected = newBrandSector == sec
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) roseAccent else bgElevated)
                                        .clickable { newBrandSector = sec }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(sec, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgElevated)
                                .padding(11.dp)
                        ) {
                            BasicTextField(
                                value = newBrandTagline,
                                onValueChange = { newBrandTagline = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color(0xFFE2E8F0), fontSize = 12.5.sp),
                                cursorBrush = SolidColor(shopifyGreen),
                                decorationBox = { inner ->
                                    if (newBrandTagline.isEmpty()) Text("Slogan / univers de marque…", color = Color(0xFF64748B), fontSize = 12.sp)
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(shopifyGreen)
                                .clickable {
                                    if (newBrandName.isNotBlank()) {
                                        onCreateOwnedBrand(newBrandName.trim(), newBrandSector, newBrandTagline.ifBlank { "Édition limitée artiste" })
                                        newBrandName = ""
                                        newBrandTagline = ""
                                    }
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Lancer la boutique", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    gameState.ownedBrands.forEach { br ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCard)
                                .border(1.dp, shopifyGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(br.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text(Lot1Catalog.formatCurrencyEuro(br.value), color = Color(0xFFF59E0B), fontSize = 13.sp, fontWeight = FontWeight.Black)
                            }
                            Text("${br.sector} · ${br.tagline}", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                            Text("Drops (${br.collections.size}) : ${br.collections.joinToString().ifBlank { "Aucun" }}", color = Color(0xFFE2E8F0), fontSize = 11.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgElevated)
                                        .padding(9.dp)
                                ) {
                                    BasicTextField(
                                        value = collectionDraft,
                                        onValueChange = { collectionDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                        cursorBrush = SolidColor(shopifyGreen),
                                        decorationBox = { inner ->
                                            if (collectionDraft.isEmpty()) Text("Nouveau drop / produit…", color = Color(0xFF64748B), fontSize = 11.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(roseAccent)
                                        .clickable {
                                            if (collectionDraft.isNotBlank()) {
                                                onAddBrandCollection(br.id, collectionDraft.trim())
                                                collectionDraft = ""
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text("+ Drop", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                "campaigns" -> {
                    val targetName = gameState.ownedBrands.firstOrNull()?.name ?: gameState.artist.stageName
                    listOf(
                        Triple("Campagne AllGram & AllTok", "Social Ads", 650L),
                        Triple("Pop-up Store Paris / Londres", "Retail", 1800L),
                        Triple("Affichage international LED", "Billboard", 3200L)
                    ).forEach { (title, channel, cost) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCard)
                                .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                .clickable { onLaunchBrandCampaign(targetName, "$title ($channel)", cost) }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Text("$targetName · $channel", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                            Text(Lot1Catalog.formatCurrencyEuro(cost), color = shopifyGreen, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    gameState.brandCampaigns.take(10).forEach { c ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgElevated)
                                .padding(12.dp)
                        ) {
                            Text("${c.brandName} · ${c.channel} → +${Lot1Catalog.formatCurrencyEuro(c.revenue)} (+${c.hypeGain} hype)", color = shopifyGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                else -> {
                    val revPartners = catalogs.appsCatalog.brands.filter { it.id in gameState.signedBrandIds }.sumOf { it.budget }
                    val revCamp = gameState.brandCampaigns.sumOf { it.revenue }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPill("Collabs signées", Lot1Catalog.formatCurrencyEuro(revPartners), shopifyGreen, Modifier.weight(1f))
                        MetricPill("Ventes campagnes", Lot1Catalog.formatCurrencyEuro(revCamp), roseAccent, Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgCard)
                            .border(1.dp, borderSubtle, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        StarzBarChart(
                            listOf(revPartners.toFloat().coerceAtLeast(1f), revCamp.toFloat().coerceAtLeast(1f), gameState.ownedBrands.sumOf { it.value }.toFloat().coerceAtLeast(1f)),
                            listOf("Collabs", "Campagnes", "Boutiques"),
                            shopifyGreen
                        )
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
                .background(Color(0xFF101218))
                .border(1.dp, borderSubtle)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("partners", "Marketplace", "sparkles"),
                Triple("owned", "Boutique", "building"),
                Triple("campaigns", "Campagnes", "megaphone"),
                Triple("reports", "Rapports", "chart")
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
                    StarzIcon(icon, if (active) shopifyGreen else Color(0xFF7D8596), size = 19.dp)
                    Text(lbl, color = if (active) Color.White else Color(0xFF7D8596), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
