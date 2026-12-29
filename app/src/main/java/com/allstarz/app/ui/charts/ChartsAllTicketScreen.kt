package com.allstarz.app.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.data.WorldCitySeed
import com.allstarz.app.core.data.WorldVenueSeed
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.TourAndStageEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.model.StageElementInstance
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor
import java.util.UUID
import kotlin.math.roundToInt

/**
 * LOT 4 Complete Charts, AllTicket/Tournées (241 cities / 51 venues) & Native AllStage Designer (54 elements).
 */
@Composable
fun ChartsAllTicketScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onPlayShow: (
        city: WorldCitySeed,
        venue: WorldVenueSeed,
        stdPrice: Int,
        premPrice: Int,
        vipPrice: Int,
        backPrice: Int,
        openerName: String,
        openerCost: Long,
        sponsorName: String,
        sponsorBonus: Long
    ) -> Unit,
    onUpdateStage: (StageDesignState) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var section by remember { mutableStateOf("charts") } // "charts" | "allticket" | "allstage"

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(top = 12.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented section bar
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    listOf(
                        "charts" to "AllCharts",
                        "allticket" to "AllTicket",
                        "allstage" to "AllStage"
                    ).forEach { (id, label) ->
                        val active = section == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) p.dockActiveBg else Color.Transparent)
                                .border(if (active) 1.dp else 0.dp, if (active) p.dockActiveBorder else Color.Transparent, RoundedCornerShape(999.dp))
                                .clickable { section = id },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) p.textPrimary else p.textSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            when (section) {
                "charts" -> ChartsSection(gameState, Modifier.weight(1f))
                "allticket" -> AllTicketSection(gameState, catalogs, onPlayShow, Modifier.weight(1f))
                else -> AllStageSection(gameState, catalogs, onUpdateStage, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ChartsSection(gameState: AllStarzGameState, modifier: Modifier = Modifier) {
    val p = LocalStarzPalette.current
    var mode by remember { mutableStateOf("singles") }
    var chartId by remember { mutableStateOf("hot100") }
    val chartDefs = if (mode == "singles") TourAndStageEngine.SINGLE_CHARTS else TourAndStageEngine.ALBUM_CHARTS
    val rows = if (mode == "singles") {
        TourAndStageEngine.buildSingleChart(gameState, chartId)
    } else {
        TourAndStageEngine.buildAlbumChart(gameState, chartId)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("singles" to "Singles (7)", "albums" to "Albums (7)").forEach { (id, label) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = mode == id,
                    onClick = {
                        mode = id
                        chartId = if (id == "singles") "hot100" else "alb200"
                    },
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text(label, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            chartDefs.forEach { (id, label) ->
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    priority = chartId == id,
                    onClick = { chartId = id },
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(label, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { row ->
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    highlighted = row.isPlayer,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${row.rank}",
                            color = if (row.rank <= 3) p.accentAmber else if (row.isPlayer) p.accentPrimary else p.textSecondary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.widthIn(min = 34.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title + if (row.isPlayer) " ★" else "",
                                color = p.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(row.artistName, color = p.textMuted, fontSize = 11.5.sp, maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Lot1Catalog.formatCompactNumber(row.score), color = p.accentSky, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text(row.deltaText, color = if (row.deltaText.startsWith("+")) p.accentEmerald else p.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllTicketSection(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onPlayShow: (
        city: WorldCitySeed,
        venue: WorldVenueSeed,
        stdPrice: Int,
        premPrice: Int,
        vipPrice: Int,
        backPrice: Int,
        openerName: String,
        openerCost: Long,
        sponsorName: String,
        sponsorBonus: Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val cities = catalogs.worldVenues.cities
    val venues = catalogs.worldVenues.venues
    val openers = catalogs.worldVenues.openers
    val sponsors = catalogs.worldVenues.sponsors

    var searchQuery by remember { mutableStateOf("") }
    var selectedCity by remember(cities) { mutableStateOf(cities.firstOrNull { it.name == "Paris" } ?: cities.firstOrNull()) }
    var selectedVenue by remember(venues) { mutableStateOf(venues.firstOrNull()) }
    var stdPrice by remember { mutableIntStateOf(38) }
    var vipPrice by remember { mutableIntStateOf(145) }
    var selectedOpenerIdx by remember { mutableIntStateOf(-1) }
    var selectedSponsorIdx by remember { mutableIntStateOf(-1) }

    val filteredCities = remember(cities, searchQuery) {
        if (searchQuery.isBlank()) cities.take(24)
        else cities.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.country.contains(searchQuery, ignoreCase = true)
        }.take(24)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tour KPI header
        val totalSold = gameState.tours.sumOf { it.totalTicketsSold }
        val totalProfit = gameState.tours.sumOf { it.totalProfit }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp, contentPadding = PaddingValues(12.dp)) {
                Column {
                    Text(Lot1Catalog.formatCompactNumber(totalSold.toLong()), color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Billets vendus", color = p.textMuted, fontSize = 10.5.sp)
                }
            }
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp, contentPadding = PaddingValues(12.dp)) {
                Column {
                    Text(Lot1Catalog.formatCurrencyEuro(totalProfit), color = p.accentEmerald, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text("Profit tournées (${cities.size} villes)", color = p.textMuted, fontSize = 10.5.sp)
                }
            }
        }

        // City search
        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(p.accentPrimary),
                decorationBox = { inner ->
                    if (searchQuery.isEmpty()) Text("Rechercher parmi ${cities.size} villes (Paris, Tokyo, Lagos...)", color = p.textMuted, fontSize = 12.sp)
                    inner()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            filteredCities.forEach { city ->
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    priority = selectedCity?.id == city.id,
                    onClick = { selectedCity = city },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("${city.name} (${city.countryCode})", color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Venue picker
        Text("Salles disponibles (${venues.size})", color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            venues.take(18).forEach { v ->
                LiquidGlassSubtleCard(
                    cornerRadius = 18.dp,
                    priority = selectedVenue?.id == v.id,
                    onClick = { selectedVenue = v },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(v.name, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text("${v.capacity} pl. · ${Lot1Catalog.formatCurrencyEuro(v.rent)}", color = p.accentSky, fontSize = 10.sp)
                    }
                }
            }
        }

        // Ticketing pricing sliders
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Billetterie AllTicket", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("Standard : $stdPrice €  ·  Premium : ${(stdPrice * 2)} €", color = p.textSecondary, fontSize = 12.sp)
                Slider(
                    value = stdPrice.toFloat(),
                    onValueChange = { stdPrice = it.roundToInt() },
                    valueRange = 18f..120f,
                    colors = SliderDefaults.colors(thumbColor = p.accentPrimary, activeTrackColor = p.accentPrimary)
                )
                Text("VIP : $vipPrice €  ·  Backstage : ${(vipPrice * 2)} €", color = p.textSecondary, fontSize = 12.sp)
                Slider(
                    value = vipPrice.toFloat(),
                    onValueChange = { vipPrice = it.roundToInt() },
                    valueRange = 90f..450f,
                    colors = SliderDefaults.colors(thumbColor = p.accentAmber, activeTrackColor = p.accentAmber)
                )
            }
        }

        // Openers & Sponsors
        if (openers.isNotEmpty()) {
            Text("Première partie (optionnel)", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                openers.forEachIndexed { idx, op ->
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        priority = selectedOpenerIdx == idx,
                        onClick = { selectedOpenerIdx = if (selectedOpenerIdx == idx) -1 else idx },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text("${op.name} (${op.costPerShow} €)", color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (sponsors.isNotEmpty()) {
            Text("Sponsor de date (optionnel)", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                sponsors.forEachIndexed { idx, sp ->
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        priority = selectedSponsorIdx == idx,
                        onClick = { selectedSponsorIdx = if (selectedSponsorIdx == idx) -1 else idx },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text("${sp.name} (+${sp.payout} €)", color = p.accentEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Book & Play button
        val city = selectedCity
        val venue = selectedVenue
        if (city != null && venue != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.accentGradient)
                    .clickable {
                        val op = openers.getOrNull(selectedOpenerIdx)
                        val sp = sponsors.getOrNull(selectedSponsorIdx)
                        onPlayShow(
                            city, venue, stdPrice, stdPrice * 2, vipPrice, vipPrice * 2,
                            op?.name ?: "", op?.costPerShow ?: 0L,
                            sp?.name ?: "", sp?.payout ?: 0L
                        )
                    }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Jouer le concert à ${city.name} · ${venue.name}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Recent stops history
        val stops = gameState.tours.flatMap { it.stops }.take(8)
        if (stops.isNotEmpty()) {
            Text("Concerts récents", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            stops.forEach { st ->
                LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${st.city} · ${st.venueName}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${st.ticketsSold}/${st.capacity} billets · Note ${st.rating}/100", color = p.textMuted, fontSize = 11.sp)
                        }
                        Text(
                            "${if (st.netProfit >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(st.netProfit)}",
                            color = if (st.netProfit >= 0) p.accentEmerald else p.accentRose,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Native Jetpack Compose Isometric / Perspective AllStage Editor (zero WebView).
 */
@Composable
private fun AllStageSection(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onUpdateStage: (StageDesignState) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val stageCatalog = catalogs.stageCatalog
    val design = gameState.stageDesign
    var selectedElementId by remember { mutableStateOf(design.elements.firstOrNull()?.id) }
    var activeCategory by remember { mutableStateOf("structure") }

    val metrics = remember(design, stageCatalog) {
        TourAndStageEngine.computeStageMetrics(design, stageCatalog)
    }
    val paletteSeed = stageCatalog.palettes.firstOrNull { it.id == design.paletteId }
    val lightSeed = stageCatalog.lightingPresets.firstOrNull { it.id == design.lightingPresetId }
    val envSeed = stageCatalog.showroomEnvs.firstOrNull { it.id == design.showroomEnvId }
    val accentCol = parseHexColor(paletteSeed?.accent ?: "#38BDF8", p.accentSky)
    val secCol = parseHexColor(lightSeed?.secondaryColor ?: "#A855F7", p.accentPrimary)
    val bgCol = parseHexColor(envSeed?.bg ?: "#0C1020", Color(0xFF0C1020))

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Native Isometric Stage Canvas Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(bgCol, Color(0xFF05060C))))
                .border(1.dp, p.glassBorder, RoundedCornerShape(26.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.62f

                // Atmospheric spotlight cones from lighting preset
                val coneLeft = Path().apply {
                    moveTo(size.width * 0.2f, 0f)
                    lineTo(cx - size.width * 0.25f, cy + 20f)
                    lineTo(cx + size.width * 0.05f, cy + 20f)
                    close()
                }
                drawPath(coneLeft, accentCol.copy(alpha = 0.14f))
                val coneRight = Path().apply {
                    moveTo(size.width * 0.8f, 0f)
                    lineTo(cx - size.width * 0.05f, cy + 20f)
                    lineTo(cx + size.width * 0.25f, cy + 20f)
                    close()
                }
                drawPath(coneRight, secCol.copy(alpha = 0.14f))

                // Perspective grid floor
                for (i in -5..5) {
                    val xOff = i * (size.width / 11f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(cx + xOff * 0.4f, size.height * 0.34f),
                        end = Offset(cx + xOff * 1.1f, size.height * 0.96f),
                        strokeWidth = 1f
                    )
                }

                // Draw each placed stage element in isometric projection
                design.elements.sortedBy { it.z }.forEach { el ->
                    val px = cx + el.x * 11f
                    val py = cy + el.z * 7.5f - el.y * 8f
                    val rw = (el.w * 10f).coerceIn(16f, size.width * 0.62f)
                    val rh = (el.h * 9f).coerceIn(10f, 68f)
                    val col = parseHexColor(el.colorHex, accentCol)
                    val isSel = el.id == selectedElementId

                    drawRect(
                        color = col.copy(alpha = 0.82f),
                        topLeft = Offset(px - rw / 2f, py - rh / 2f),
                        size = Size(rw, rh)
                    )
                    // Top bevel
                    drawRect(
                        color = Color.White.copy(alpha = if (isSel) 0.55f else 0.18f),
                        topLeft = Offset(px - rw / 2f, py - rh / 2f),
                        size = Size(rw, 4f)
                    )
                    if (isSel) {
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(px - rw / 2f - 2f, py - rh / 2f - 2f),
                            size = Size(rw + 4f, rh + 4f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
                        )
                    }
                }
            }

            // HUD Overlay badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${design.elements.size} élém. · Impact ${metrics.visualImpact}/100",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (metrics.compatibleWithVenue) Color(0xCC064E3B) else Color(0xCC881337))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(metrics.compatibilityNote, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Budget / Crew / Power HUD
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 18.dp, contentPadding = PaddingValues(10.dp)) {
                Column {
                    Text(Lot1Catalog.formatCurrencyEuro(metrics.totalBudget), color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text("Budget scène", color = p.textMuted, fontSize = 10.sp)
                }
            }
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 18.dp, contentPadding = PaddingValues(10.dp)) {
                Column {
                    Text("${metrics.totalCrew} tech", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${metrics.totalPowerKw.roundToInt()} kW", color = p.textMuted, fontSize = 10.sp)
                }
            }
        }

        // Templates row
        Text("Templates de scène (6)", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            stageCatalog.templates.forEach { tpl ->
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    priority = design.templateId == tpl.id,
                    onClick = {
                        val next = TourAndStageEngine.applyStageTemplate(tpl.id, stageCatalog)
                        selectedElementId = next.elements.firstOrNull()?.id
                        onUpdateStage(next)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(tpl.name, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Selected element controls
        val selectedEl = design.elements.firstOrNull { it.id == selectedElementId }
        if (selectedEl != null) {
            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sélection : ${selectedEl.label}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(p.accentRose.copy(alpha = 0.25f))
                                .clickable {
                                    val kept = design.elements.filterNot { it.id == selectedEl.id }
                                    selectedElementId = kept.firstOrNull()?.id
                                    onUpdateStage(design.copy(elements = kept))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("trash", p.accentRose, size = 14.dp, strokeWidthDp = 2.2f)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "←" to Pair(-1.5f, 0f),
                            "→" to Pair(1.5f, 0f),
                            "↑" to Pair(0f, -1.2f),
                            "↓" to Pair(0f, 1.2f)
                        ).forEach { (lbl, delta) ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 12.dp,
                                onClick = {
                                    val updated = design.elements.map {
                                        if (it.id == selectedEl.id) it.copy(
                                            x = (it.x + delta.first).coerceIn(-10f, 10f),
                                            z = (it.z + delta.second).coerceIn(-7f, 7f)
                                        ) else it
                                    }
                                    onUpdateStage(design.copy(elements = updated))
                                },
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text(lbl, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }

        // Palettes row
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stageCatalog.palettes.forEach { pal ->
                val sel = design.paletteId == pal.id
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(pal.accent))
                        .border(if (sel) 3.dp else 1.dp, Color.White.copy(alpha = if (sel) 1f else 0.3f), CircleShape)
                        .clickable { onUpdateStage(design.copy(paletteId = pal.id)) }
                )
            }
        }

        // 54-element catalog by category
        Text("Catalogue AllStage (${stageCatalog.elements.size} éléments)", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("structure" to "Struct.", "screen" to "Écrans", "equipment" to "Lum./Son", "decor" to "Décor").forEach { (id, lbl) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = activeCategory == id,
                    onClick = { activeCategory = id },
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        stageCatalog.elements.filter { it.category == activeCategory }.forEach { item ->
            LiquidGlassSubtleCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                onClick = {
                    val inst = StageElementInstance(
                        id = "el_${UUID.randomUUID().toString().take(6)}",
                        type = item.type,
                        category = item.category,
                        label = item.label,
                        x = ((design.elements.size % 5) - 2) * 2.4f,
                        y = if (item.category == "screen") 2.6f else 0f,
                        z = if (item.category == "screen") -4.5f else 0f,
                        w = item.w, h = item.h, d = item.d,
                        colorHex = paletteSeed?.accent ?: item.color
                    )
                    selectedElementId = inst.id
                    onUpdateStage(design.copy(elements = design.elements + inst))
                },
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${item.crew} tech · ${item.powerKw} kW · Impact +${item.impact}", color = p.textMuted, fontSize = 10.5.sp)
                    }
                    Text("+ ${Lot1Catalog.formatCurrencyEuro(item.buildCost)}", color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
