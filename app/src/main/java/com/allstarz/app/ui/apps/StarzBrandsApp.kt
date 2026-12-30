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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native Starz Brands App:
 * Mes Marques (create brand + collections) | Partenaires (11 brands) | Campagnes | Rapports.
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
    val p = LocalStarzPalette.current
    val accent = Color(0xFFF43F5E)
    var activeTab by remember { mutableStateOf("partners") }
    var sectorFilter by remember { mutableStateOf("Tous") }
    var newBrandName by remember { mutableStateOf("") }
    var newBrandSector by remember { mutableStateOf("Mode") }
    var newBrandTagline by remember { mutableStateOf("") }
    var collectionDraft by remember { mutableStateOf("") }

    val sectors = listOf("Tous", "Mode", "Luxe", "Beauté", "Technologie", "Sport")
    val tabs = listOf(
        AppTabItem("partners", "Partenaires", "sparkles"),
        AppTabItem("owned", "Mes marques", "building"),
        AppTabItem("campaigns", "Campagnes", "megaphone"),
        AppTabItem("reports", "Rapports", "chart")
    )

    StarzAppChrome(
        title = "Starz Brands",
        subtitle = "${gameState.ownedBrands.size} marque(s) · ${gameState.signedBrandIds.size} contrat(s)",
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
                "partners" -> {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sectors.forEach { s ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = sectorFilter == s,
                                onClick = { sectorFilter = s },
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(s, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    catalogs.appsCatalog.brands.filter { sectorFilter == "Tous" || it.sector == sectorFilter }.forEach { b ->
                        val signed = b.id in gameState.signedBrandIds
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 19.dp,
                            highlighted = signed,
                            onClick = { if (!signed) onSignBrand(b.id) },
                            contentPadding = PaddingValues(13.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(parseHexColor(b.accent, accent)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(b.code, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${b.sector} · Min ${b.minFame} not. · ${b.positioning}", color = p.textMuted, fontSize = 10.5.sp, maxLines = 1)
                                }
                                Text(
                                    if (signed) "SIGNÉ" else "+${Lot1Catalog.formatCurrencyEuro(b.budget)}",
                                    color = if (signed) p.accentEmerald else p.accentSky,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                "owned" -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Fonder ma propre marque (2 500 €)", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                                BasicTextField(
                                    value = newBrandName,
                                    onValueChange = { newBrandName = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(accent),
                                    decorationBox = { inner ->
                                        if (newBrandName.isEmpty()) Text("Nom de la marque (ex: Nova Studio)…", color = p.textMuted, fontSize = 12.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Mode", "Beauté", "Luxe", "Audio", "Sport").forEach { sec ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 999.dp,
                                        priority = newBrandSector == sec,
                                        onClick = { newBrandSector = sec },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(sec, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                                BasicTextField(
                                    value = newBrandTagline,
                                    onValueChange = { newBrandTagline = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = p.textSecondary, fontSize = 12.5.sp),
                                    cursorBrush = SolidColor(accent),
                                    decorationBox = { inner ->
                                        if (newBrandTagline.isEmpty()) Text("Slogan / univers de marque…", color = p.textMuted, fontSize = 12.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accent)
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
                                Text("Lancer la marque", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    gameState.ownedBrands.forEach { br ->
                        LiquidGlassCard(cornerRadius = 18.dp, highlighted = true, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(br.name, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(Lot1Catalog.formatCurrencyEuro(br.value), color = p.accentAmber, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text("${br.sector} · ${br.tagline}", color = p.textMuted, fontSize = 11.sp)
                                Text("Collections (${br.collections.size}) : ${br.collections.joinToString().ifBlank { "Aucune" }}", color = p.textSecondary, fontSize = 11.5.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 12.dp, contentPadding = PaddingValues(8.dp)) {
                                        BasicTextField(
                                            value = collectionDraft,
                                            onValueChange = { collectionDraft = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = p.textPrimary, fontSize = 12.sp),
                                            cursorBrush = SolidColor(accent),
                                            decorationBox = { inner ->
                                                if (collectionDraft.isEmpty()) Text("Nouveau drop/produit…", color = p.textMuted, fontSize = 11.sp)
                                                inner()
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Text(
                                        "+ Drop",
                                        color = accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.clickable {
                                            if (collectionDraft.isNotBlank()) {
                                                onAddBrandCollection(br.id, collectionDraft.trim())
                                                collectionDraft = ""
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                "campaigns" -> {
                    val targetName = gameState.ownedBrands.firstOrNull()?.name ?: gameState.artist.stageName
                    listOf(
                        Triple("Campagne AllGram & AllTok", "Réseaux", 650L),
                        Triple("Pop-up Store Paris / Londres", "Événement", 1800L),
                        Triple("Affichage international LED", "Outdoor", 3200L)
                    ).forEach { (title, channel, cost) ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            onClick = { onLaunchBrandCampaign(targetName, "$title ($channel)", cost) },
                            contentPadding = PaddingValues(13.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("$targetName · $channel", color = p.textMuted, fontSize = 11.sp)
                                }
                                Text(Lot1Catalog.formatCurrencyEuro(cost), color = accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    gameState.brandCampaigns.take(10).forEach { c ->
                        LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                            Text("${c.brandName} · ${c.channel} → +${Lot1Catalog.formatCurrencyEuro(c.revenue)} (+${c.hypeGain} hype)", color = p.accentEmerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                else -> {
                    val revPartners = catalogs.appsCatalog.brands.filter { it.id in gameState.signedBrandIds }.sumOf { it.budget }
                    val revCamp = gameState.brandCampaigns.sumOf { it.revenue }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("Partenariats", Lot1Catalog.formatCurrencyEuro(revPartners), p.accentEmerald, Modifier.weight(1f))
                        MetricPill("Campagnes", Lot1Catalog.formatCurrencyEuro(revCamp), accent, Modifier.weight(1f))
                    }
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                        StarzBarChart(
                            listOf(revPartners.toFloat().coerceAtLeast(1f), revCamp.toFloat().coerceAtLeast(1f), gameState.ownedBrands.sumOf { it.value }.toFloat().coerceAtLeast(1f)),
                            listOf("Contrats", "Campagnes", "Val. marques"),
                            accent
                        )
                    }
                }
            }
        }
    }
}
