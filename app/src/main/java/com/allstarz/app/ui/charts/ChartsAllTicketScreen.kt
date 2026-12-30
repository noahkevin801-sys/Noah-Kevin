package com.allstarz.app.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import com.allstarz.app.core.engine.StudioData
import com.allstarz.app.core.engine.TourAndStageEngine
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.SavedStageProject
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.model.StageElementInstance
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.stage3d.AllStage3dViewport
import com.allstarz.app.ui.stage3d.StageCameraPreset
import com.allstarz.app.ui.studio.parseHexColor
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * ALL STARZ 2.1.3 — Complete Charts + AllTicket 7-Step Organizer + Synchronized AllStage Builder.
 * - AllCharts: Singles / Albums / EP / Artistes, Global / National, Hebdo / Mensuel, sparkline Canvas, AllStage integrated tab
 * - AllTicket: Dashboard, 7-step Tour Organizer (Concept, Show, Schedule, Movie, Tickets & Money, Vérification, Publication),
 *              241 cities / 8 regions, 8-50 track Setlist editor, Haversine distance, Reports
 * - AllStage: Strict preview selection synchronization + full element inspector
 */
@Composable
fun ChartsAllTicketScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    initialSection: String = "charts",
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
    onCreateBlankStage: () -> Unit = {},
    onCreateTemplateStage: (String) -> Unit = {},
    onOpenStageProject: (String) -> Unit = {},
    onRenameStageProject: (projectId: String, newName: String) -> Unit = { _, _ -> },
    onDuplicateStageProject: (String) -> Unit = {},
    onToggleFavStageProject: (String) -> Unit = {},
    onAssociateStageTour: (projectId: String, tourId: String?) -> Unit = { _, _ -> },
    onDeleteStageProject: (String) -> Unit = {},
    onSaveTourDraft: (
        name: String,
        typeId: String,
        concept: String,
        movieTitle: String,
        hasFilm: Boolean,
        setlistIds: List<String>,
        stageTemplateId: String,
        distanceKm: Double
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }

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
            // Segmented section bar: Charts <-> AllTicket <-> AllStage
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
                        "allstage" to "All Stage"
                    ).forEach { (id, label) ->
                        val active = section == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) p.dockActiveBg else Color.Transparent)
                                .border(
                                    if (active) 1.dp else 0.dp,
                                    if (active) p.dockActiveBorder else Color.Transparent,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { section = id },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) p.textPrimary else p.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            when (section) {
                "charts" -> ChartsSection(
                    gameState = gameState,
                    onJumpToAllTicket = { section = "allticket" },
                    onJumpToAllStage = { section = "allstage" },
                    modifier = Modifier.weight(1f)
                )
                "allticket" -> AllTicketSection(
                    gameState = gameState,
                    catalogs = catalogs,
                    onPlayShow = onPlayShow,
                    onJumpToAllStage = { section = "allstage" },
                    onSaveTourDraft = onSaveTourDraft,
                    modifier = Modifier.weight(1f)
                )
                else -> AllStageSection(
                    gameState = gameState,
                    catalogs = catalogs,
                    onUpdateStage = onUpdateStage,
                    onCreateBlankStage = onCreateBlankStage,
                    onCreateTemplateStage = onCreateTemplateStage,
                    onOpenStageProject = onOpenStageProject,
                    onRenameStageProject = onRenameStageProject,
                    onDuplicateStageProject = onDuplicateStageProject,
                    onToggleFavStageProject = onToggleFavStageProject,
                    onAssociateStageTour = onAssociateStageTour,
                    onDeleteStageProject = onDeleteStageProject,
                    onJumpToAllTicket = { section = "allticket" },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ChartsSection(
    gameState: AllStarzGameState,
    onJumpToAllTicket: () -> Unit,
    onJumpToAllStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var mode by remember { mutableStateOf("singles") } // singles | albums | ep | artists
    var scope by remember { mutableStateOf("global") } // global | national
    var period by remember { mutableStateOf("weekly") } // weekly | monthly
    var chartId by remember { mutableStateOf("hot100") }

    val chartDefs = when (mode) {
        "singles" -> TourAndStageEngine.SINGLE_CHARTS
        "albums", "ep" -> TourAndStageEngine.ALBUM_CHARTS
        else -> listOf("top_artists" to "Top Artistes", "rising" to "Révélations", "touring" to "Live Power")
    }

    val periodMult = if (period == "monthly") 4L else 1L
    val scopeMult = if (scope == "global") 1.0 else 0.42

    val rows = remember(gameState, mode, chartId, scope, period) {
        when (mode) {
            "singles" -> TourAndStageEngine.buildSingleChart(gameState, chartId).map {
                it.copy(score = max(100L, (it.score * periodMult * scopeMult).toLong()))
            }
            "albums" -> TourAndStageEngine.buildAlbumChart(gameState, chartId).map {
                it.copy(score = max(150L, (it.score * periodMult * scopeMult).toLong()))
            }
            "ep" -> {
                val epList = gameState.projects.filter { it.format == "ep" || it.trackIds.size in 3..6 }
                val base = epList.map {
                    com.allstarz.app.core.engine.ChartRow(0, "${it.title} (EP)", gameState.artist.stageName, max(500L, (it.totalStreams * scopeMult).toLong()), "+3", true)
                } + gameState.rivals.take(8).mapIndexed { idx, r ->
                    com.allstarz.app.core.engine.ChartRow(
                        0,
                        listOf("Neon Tape", "Velvet EP", "Midnight Cuts", "Polaris", "Mirage", "Aura", "Echoes", "Horizon")[idx % 8],
                        r.name,
                        max(900L, ((r.monthlyListeners / 3L) * periodMult * scopeMult).toLong()),
                        if (idx % 2 == 0) "+${idx + 1}" else "-1",
                        false
                    )
                }
                base.sortedByDescending { it.score }.mapIndexed { i, r -> r.copy(rank = i + 1) }
            }
            else -> {
                val allArtists = buildList {
                    add(
                        com.allstarz.app.core.engine.ChartRow(
                            0,
                            gameState.artist.stageName,
                            "${Lot1Catalog.formatCompactNumber(gameState.artist.fans)} fans · ${gameState.artist.concertsPlayed} concerts",
                            max(100L, ((gameState.artist.monthlyListeners + gameState.artist.fans * 4L + gameState.artist.concertsPlayed * 2500L) * scopeMult).toLong()),
                            "+${max(1, gameState.artist.hype / 12)}",
                            true
                        )
                    )
                    gameState.rivals.forEachIndexed { idx, r ->
                        val sc = when (chartId) {
                            "touring" -> r.fans * 3L + r.fame * 4000L
                            "rising" -> r.monthlyListeners + r.fame * 2500L
                            else -> r.monthlyListeners + r.fans * 4L
                        }
                        add(
                            com.allstarz.app.core.engine.ChartRow(
                                0,
                                r.name,
                                "${r.city} · ${r.genreId.uppercase()}",
                                max(500L, (sc * scopeMult).toLong()),
                                if (idx % 3 == 0) "+2" else if (idx % 3 == 1) "=" else "-1",
                                false
                            )
                        )
                    }
                }
                allArtists.sortedByDescending { it.score }.mapIndexed { i, r -> r.copy(rank = i + 1) }
            }
        }
    }

    val playerRow = rows.firstOrNull { it.isPlayer }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        // Player rank KPI & sparkline evolution + cross-navigation
        LiquidGlassCard(cornerRadius = 22.dp, highlighted = playerRow != null, contentPadding = PaddingValues(13.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (playerRow != null) "Position actuelle : #${playerRow.rank}" else "Non classé · Publie un titre",
                            color = p.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val peak = gameState.artist.bestChartRank.takeIf { it < 900 }?.let { "#$it" } ?: "—"
                        val wks = gameState.chartSnapshots.size.coerceAtLeast(1)
                        Text(
                            "Peak $peak · $wks sem. suivies · ${if (scope == "global") "Global" else "National"}",
                            color = p.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentSky.copy(alpha = 0.2f))
                                .clickable { onJumpToAllTicket() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("AllTicket", color = p.accentSky, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentPrimary.copy(alpha = 0.2f))
                                .clickable { onJumpToAllStage() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("All Stage", color = p.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Compose Canvas rank sparkline
                val snaps = gameState.chartSnapshots.sortedBy { it.week }
                if (snaps.size >= 2) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        val maxScore = snaps.maxOf { it.playerTopScore.coerceAtLeast(1L) }.toFloat()
                        val minScore = snaps.minOf { it.playerTopScore }.toFloat()
                        val range = (maxScore - minScore).coerceAtLeast(1f)
                        val stepX = size.width / (snaps.size - 1).coerceAtLeast(1)
                        val path = Path()
                        snaps.forEachIndexed { i, sn ->
                            val x = i * stepX
                            val norm = (sn.playerTopScore - minScore) / range
                            val y = size.height - 8f - (norm * (size.height - 16f))
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            drawCircle(p.accentEmerald, radius = 4f, center = Offset(x, y))
                        }
                        drawPath(path, p.accentEmerald, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                    }
                }
            }
        }

        // Category tabs: Singles / Albums / EP / Artistes
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("singles" to "Singles", "albums" to "Albums", "ep" to "EP", "artists" to "Artistes").forEach { (id, label) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = mode == id,
                    onClick = {
                        mode = id
                        chartId = when (id) {
                            "singles" -> "hot100"
                            "albums", "ep" -> "alb200"
                            else -> "top_artists"
                        }
                    },
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(label, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Global/National + Weekly/Monthly pills
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("global" to "Global", "national" to "National").forEach { (id, lbl) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = scope == id,
                    onClick = { scope = id },
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            listOf("weekly" to "Hebdo", "monthly" to "Mensuel").forEach { (id, lbl) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = period == id,
                    onClick = { period = id },
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Sub-chart horizontal filter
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(label, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Ranked chart rows
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            rows.forEach { row ->
                val isUp = row.deltaText.startsWith("+")
                val isDown = row.deltaText.startsWith("-")
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    highlighted = row.isPlayer,
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.widthIn(min = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "#${row.rank}",
                                color = if (row.rank <= 3) p.accentAmber else if (row.isPlayer) p.accentPrimary else p.textSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = row.deltaText,
                                color = when {
                                    isUp -> p.accentEmerald
                                    isDown -> p.accentRose
                                    else -> p.textMuted
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        StarzGeneratedArtwork(
                            seed = "chart_${row.artistName}_${row.title}",
                            title = row.title,
                            subtitle = row.artistName,
                            kind = if (row.isPlayer) ArtworkKind.COVER else ArtworkKind.CHART_BADGE,
                            accentHex = if (row.rank <= 3) "#F59E0B" else if (row.isPlayer) "#8B5CF6" else null,
                            widthPx = 140,
                            heightPx = 140,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title + if (row.isPlayer) " ★" else "",
                                color = p.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(row.artistName, color = p.textMuted, fontSize = 11.sp, maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Lot1Catalog.formatCompactNumber(row.score), color = p.accentSky, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (period == "weekly") "/sem." else "/mois", color = p.textMuted, fontSize = 9.5.sp)
                        }
                    }
                }
            }
        }
    }
}

private val ALLTICKET_REGIONS = listOf(
    "Toutes", "Europe", "Amérique du Nord", "Amérique du Sud", "Asie", "Afrique", "Moyen-Orient", "Océanie"
)

private val ORGANIZER_STEPS = listOf(
    "Concept", "Show", "Schedule", "Movie", "Tickets", "Vérif.", "Publier"
)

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
    onJumpToAllStage: () -> Unit,
    onSaveTourDraft: (
        name: String,
        typeId: String,
        concept: String,
        movieTitle: String,
        hasFilm: Boolean,
        setlistIds: List<String>,
        stageTemplateId: String,
        distanceKm: Double
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val cities = catalogs.worldVenues.cities
    val venues = catalogs.worldVenues.venues
    val openers = catalogs.worldVenues.openers
    val sponsors = catalogs.worldVenues.sponsors

    var ticketMode by remember { mutableStateOf("quick") } // "quick" | "organizer" | "reports"
    var orgStep by remember { mutableIntStateOf(0) } // 0..6 (7 steps)

    // 7-step organizer draft state
    var tourName by remember { mutableStateOf("${gameState.artist.stageName} World Tour") }
    var tourTypeId by remember { mutableStateOf("world_tour") }
    var tourConcept by remember { mutableStateOf("Show immersif son, lumières & visuels LED.") }
    var stageTemplateId by remember { mutableStateOf(gameState.stageDesign.templateId) }
    var selectedRegion by remember { mutableStateOf("Toutes") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCity by remember(cities) { mutableStateOf(cities.firstOrNull { it.name == "Paris" } ?: cities.firstOrNull()) }
    var selectedVenue by remember(venues) { mutableStateOf(venues.firstOrNull()) }
    val scheduledCities = remember { mutableStateListOf<WorldCitySeed>() }
    val setlistIds = remember { mutableStateListOf<String>().apply { addAll(gameState.songs.take(8).map { it.id }) } }
    var hasFilm by remember { mutableStateOf(false) }
    var movieTitle by remember { mutableStateOf("${gameState.artist.stageName}: Live Movie") }
    var stdPrice by remember { mutableIntStateOf(38) }
    var vipPrice by remember { mutableIntStateOf(145) }
    var selectedOpenerIdx by remember { mutableIntStateOf(-1) }
    var selectedSponsorIdx by remember { mutableIntStateOf(-1) }

    val filteredCities = remember(cities, searchQuery, selectedRegion) {
        cities.filter { c ->
            val regionOk = selectedRegion == "Toutes" ||
                c.continent.contains(selectedRegion, ignoreCase = true) ||
                c.region.contains(selectedRegion, ignoreCase = true)
            val queryOk = searchQuery.isBlank() ||
                c.name.contains(searchQuery, ignoreCase = true) ||
                c.country.contains(searchQuery, ignoreCase = true)
            regionOk && queryOk
        }.take(28)
    }

    val routeDistanceKm = remember(scheduledCities.size) {
        var total = 0.0
        for (i in 0 until scheduledCities.size - 1) {
            total += TourAndStageEngine.haversineKm(scheduledCities[i], scheduledCities[i + 1])
        }
        (total * 10.0).roundToInt() / 10.0
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode switcher: Concert rapide | Organisateur 7 étapes | Rapports
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("quick" to "Show Rapide", "organizer" to "7 Étapes", "reports" to "Rapports").forEach { (id, lbl) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = ticketMode == id,
                    onClick = { ticketMode = id },
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(lbl, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        val totalSold = gameState.tours.sumOf { it.totalTicketsSold }
        val totalProfit = gameState.tours.sumOf { it.totalProfit }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 18.dp, contentPadding = PaddingValues(11.dp)) {
                Column {
                    Text(Lot1Catalog.formatCompactNumber(totalSold.toLong()), color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Billets vendus", color = p.textMuted, fontSize = 10.sp)
                }
            }
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 18.dp, contentPadding = PaddingValues(11.dp)) {
                Column {
                    Text(Lot1Catalog.formatCurrencyEuro(totalProfit), color = p.accentEmerald, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text("Profit (${cities.size} villes)", color = p.textMuted, fontSize = 10.sp)
                }
            }
        }

        when (ticketMode) {
            "organizer" -> {
                // Step bar (7 steps)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ORGANIZER_STEPS.forEachIndexed { idx, label ->
                        LiquidGlassSubtleCard(
                            cornerRadius = 999.dp,
                            priority = orgStep == idx,
                            onClick = { orgStep = idx },
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text("${idx + 1}. $label", color = if (orgStep == idx) p.textPrimary else p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (orgStep) {
                            0 -> {
                                Text("Étape 1 · Concept de tournée", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = tourName,
                                        onValueChange = { tourName = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                        cursorBrush = SolidColor(p.accentPrimary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TourAndStageEngine.TOUR_TYPES.forEach { (id, lbl) ->
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 999.dp,
                                            priority = tourTypeId == id,
                                            onClick = { tourTypeId = id },
                                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = tourConcept,
                                        onValueChange = { tourConcept = it },
                                        textStyle = TextStyle(color = p.textSecondary, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(p.accentPrimary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            1 -> {
                                Text("Étape 2 · Show & Setlist (8 à 50 titres)", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                val totalDurSec = setlistIds.sumOf { id -> gameState.songs.firstOrNull { it.id == id }?.durationSec ?: 195 }
                                Text(
                                    "${setlistIds.size} titre(s) · Durée estimée ${totalDurSec / 60} min ${totalDurSec % 60} s",
                                    color = if (setlistIds.size in 8..50) p.accentEmerald else p.accentAmber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    catalogs.stageCatalog.templates.forEach { tpl ->
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 999.dp,
                                            priority = stageTemplateId == tpl.id,
                                            onClick = { stageTemplateId = tpl.id },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(tpl.name, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.accentPrimary.copy(alpha = 0.22f))
                                            .clickable { onJumpToAllStage() }
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text("Ouvrir All Stage", color = p.accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                if (gameState.songs.isEmpty()) {
                                    Text("Enregistre des singles au Studio pour remplir ta setlist.", color = p.textMuted, fontSize = 12.sp)
                                } else {
                                    gameState.songs.take(50).forEachIndexed { idx, s ->
                                        val selectedIdx = setlistIds.indexOf(s.id)
                                        val inList = selectedIdx >= 0
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (inList) p.accentPrimary.copy(alpha = 0.14f) else p.glassSubtleBg)
                                                .clickable {
                                                    if (inList) setlistIds.remove(s.id)
                                                    else if (setlistIds.size < 50) setlistIds.add(s.id)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                if (inList) "#${selectedIdx + 1}" else "+${idx + 1}",
                                                color = if (inList) p.accentPrimary else p.textMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.title, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                Text(StudioData.formatDurationMMSS(s.durationSec), color = p.textMuted, fontSize = 10.sp)
                                            }
                                            if (inList && selectedIdx > 0) {
                                                StarzIcon(
                                                    "arrow_up",
                                                    p.textSecondary,
                                                    size = 15.dp,
                                                    modifier = Modifier.clickable {
                                                        val tmp = setlistIds[selectedIdx - 1]
                                                        setlistIds[selectedIdx - 1] = setlistIds[selectedIdx]
                                                        setlistIds[selectedIdx] = tmp
                                                    }
                                                )
                                            }
                                            if (inList && selectedIdx < setlistIds.lastIndex) {
                                                StarzIcon(
                                                    "arrow_down",
                                                    p.textSecondary,
                                                    size = 15.dp,
                                                    modifier = Modifier.clickable {
                                                        val tmp = setlistIds[selectedIdx + 1]
                                                        setlistIds[selectedIdx + 1] = setlistIds[selectedIdx]
                                                        setlistIds[selectedIdx] = tmp
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> {
                                Text("Étape 3 · Itinéraire (${cities.size} villes / 8 régions)", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ALLTICKET_REGIONS.forEach { reg ->
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 999.dp,
                                            priority = selectedRegion == reg,
                                            onClick = { selectedRegion = reg },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(reg, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)) {
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(p.accentPrimary),
                                        decorationBox = { inner ->
                                            if (searchQuery.isEmpty()) Text("Rechercher une ville…", color = p.textMuted, fontSize = 12.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    filteredCities.forEach { c ->
                                        val added = scheduledCities.any { it.id == c.id }
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 999.dp,
                                            priority = added,
                                            onClick = {
                                                if (added) scheduledCities.removeAll { it.id == c.id }
                                                else scheduledCities.add(c)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("${if (added) "✓ " else "+ "}${c.name}", color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    "Étapes prévues : ${scheduledCities.size} · Distance Haversine : $routeDistanceKm km",
                                    color = p.accentSky,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            3 -> {
                                Text("Étape 4 · Film de concert (Tour Movie)", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                LiquidGlassSubtleCard(
                                    cornerRadius = 14.dp,
                                    priority = hasFilm,
                                    onClick = { hasFilm = !hasFilm },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Text(
                                        if (hasFilm) "Tournage du film officiel : ACTIVÉ (+bonus revenus)" else "Activer la captation vidéo & sortie cinéma",
                                        color = p.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (hasFilm) {
                                    LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                        BasicTextField(
                                            value = movieTitle,
                                            onValueChange = { movieTitle = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            cursorBrush = SolidColor(p.accentPrimary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            4 -> {
                                Text("Étape 5 · Billetterie & Tarifs", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Standard : $stdPrice € · Premium : ${stdPrice * 2} €", color = p.textSecondary, fontSize = 12.sp)
                                Slider(
                                    value = stdPrice.toFloat(),
                                    onValueChange = { stdPrice = it.roundToInt() },
                                    valueRange = 18f..120f,
                                    colors = SliderDefaults.colors(thumbColor = p.accentPrimary, activeTrackColor = p.accentPrimary)
                                )
                                Text("VIP : $vipPrice € · Backstage : ${vipPrice * 2} €", color = p.textSecondary, fontSize = 12.sp)
                                Slider(
                                    value = vipPrice.toFloat(),
                                    onValueChange = { vipPrice = it.roundToInt() },
                                    valueRange = 90f..450f,
                                    colors = SliderDefaults.colors(thumbColor = p.accentAmber, activeTrackColor = p.accentAmber)
                                )
                            }

                            5 -> {
                                Text("Étape 6 · Vérification complète", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text("• Nom : $tourName", color = p.textSecondary, fontSize = 12.5.sp)
                                Text("• Format : ${TourAndStageEngine.TOUR_TYPES.firstOrNull { it.first == tourTypeId }?.second ?: tourTypeId}", color = p.textSecondary, fontSize = 12.5.sp)
                                Text("• Setlist : ${setlistIds.size} titres ${if (setlistIds.size in 8..50) "✓" else "(conseillé 8–50)"}", color = p.textSecondary, fontSize = 12.5.sp)
                                Text("• Itinéraire : ${scheduledCities.size} ville(s) · $routeDistanceKm km", color = p.textSecondary, fontSize = 12.5.sp)
                                Text("• Scène All Stage : $stageTemplateId", color = p.textSecondary, fontSize = 12.5.sp)
                                Text("• Billetterie : Std $stdPrice € / VIP $vipPrice €", color = p.textSecondary, fontSize = 12.5.sp)
                                Text("• Film concert : ${if (hasFilm) movieTitle else "Non prévu"}", color = p.textSecondary, fontSize = 12.5.sp)
                            }

                            else -> {
                                Text("Étape 7 · Publication de la tournée", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text("La tournée sera enregistrée dans AllTicket, synchronisée avec AllPress et prête pour lancer tes dates.", color = p.textSecondary, fontSize = 12.5.sp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.accentGradient)
                                        .clickable {
                                            onSaveTourDraft(
                                                tourName.ifBlank { "Nouvelle Tournée" },
                                                tourTypeId,
                                                tourConcept,
                                                movieTitle,
                                                hasFilm,
                                                setlistIds.toList(),
                                                stageTemplateId,
                                                routeDistanceKm
                                            )
                                            ticketMode = "reports"
                                        }
                                        .padding(vertical = 13.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Publier la tournée officielle", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            if (orgStep > 0) {
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    onClick = { orgStep -= 1 },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Précédent", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else Spacer(modifier = Modifier.size(1.dp))

                            if (orgStep < 6) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.accentPrimary)
                                        .clickable { orgStep += 1 }
                                        .padding(horizontal = 18.dp, vertical = 8.dp)
                                ) {
                                    Text("Suivant", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            "reports" -> {
                if (gameState.tours.isEmpty()) {
                    Text("Aucune tournée enregistrée. Utilise l'Organisateur 7 étapes ou joue un concert rapide.", color = p.textMuted, fontSize = 12.5.sp)
                } else {
                    gameState.tours.forEach { tr ->
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tr.name, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(tr.status.uppercase(), color = p.accentEmerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text("${tr.stops.size} dates · ${tr.setlistSongIds.size} titres · ${tr.totalDistanceKm} km", color = p.textMuted, fontSize = 11.sp)
                                if (tr.hasConcertFilm) {
                                    Text("Film : ${tr.movieTitle}", color = p.accentAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Revenus ${Lot1Catalog.formatCurrencyEuro(tr.totalRevenue)} · Profit ${Lot1Catalog.formatCurrencyEuro(tr.totalProfit)}",
                                    color = p.accentSky,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // Quick concert booking (all 241 cities / 8 regions)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ALLTICKET_REGIONS.forEach { reg ->
                        LiquidGlassSubtleCard(
                            cornerRadius = 999.dp,
                            priority = selectedRegion == reg,
                            onClick = { selectedRegion = reg },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(reg, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(p.accentPrimary),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) Text("Rechercher parmi ${cities.size} villes…", color = p.textMuted, fontSize = 12.sp)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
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

                Text("Salles (${venues.size})", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    venues.take(18).forEach { v ->
                        LiquidGlassSubtleCard(
                            cornerRadius = 16.dp,
                            priority = selectedVenue?.id == v.id,
                            onClick = { selectedVenue = v },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column {
                                Text(v.name, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                Text("${v.capacity} pl. · ${Lot1Catalog.formatCurrencyEuro(v.rent)}", color = p.accentSky, fontSize = 10.sp)
                            }
                        }
                    }
                }

                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Billetterie AllTicket", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Standard : $stdPrice € · VIP : $vipPrice €", color = p.textSecondary, fontSize = 12.sp)
                        Slider(
                            value = stdPrice.toFloat(),
                            onValueChange = { stdPrice = it.roundToInt() },
                            valueRange = 18f..120f,
                            colors = SliderDefaults.colors(thumbColor = p.accentPrimary, activeTrackColor = p.accentPrimary)
                        )
                        Slider(
                            value = vipPrice.toFloat(),
                            onValueChange = { vipPrice = it.roundToInt() },
                            valueRange = 90f..450f,
                            colors = SliderDefaults.colors(thumbColor = p.accentAmber, activeTrackColor = p.accentAmber)
                        )
                    }
                }

                if (openers.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        openers.forEachIndexed { idx, op ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = selectedOpenerIdx == idx,
                                onClick = { selectedOpenerIdx = if (selectedOpenerIdx == idx) -1 else idx },
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text("${op.name} (${op.costPerShow} €)", color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (sponsors.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sponsors.forEachIndexed { idx, sp ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = selectedSponsorIdx == idx,
                                onClick = { selectedSponsorIdx = if (selectedSponsorIdx == idx) -1 else idx },
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text("${sp.name} (+${sp.payout} €)", color = p.accentEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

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
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Jouer à ${city.name} · ${venue.name}", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                val stops = gameState.tours.flatMap { it.stops }.take(8)
                if (stops.isNotEmpty()) {
                    Text("Derniers concerts", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    stops.forEach { st ->
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(11.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${st.city} · ${st.venueName}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${st.ticketsSold}/${st.capacity} · Note ${st.rating}/100", color = p.textMuted, fontSize = 10.5.sp)
                                }
                                Text(
                                    "${if (st.netProfit >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(st.netProfit)}",
                                    color = if (st.netProfit >= 0) p.accentEmerald else p.accentRose,
                                    fontSize = 12.5.sp,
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

/**
 * Synchronized Native Jetpack Compose AllStage Builder.
 * Strictly displays the currently selected template/element with live tap selection & inspector.
 */
@Composable
private fun AllStageSection(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onUpdateStage: (StageDesignState) -> Unit,
    onCreateBlankStage: () -> Unit = {},
    onCreateTemplateStage: (String) -> Unit = {},
    onOpenStageProject: (String) -> Unit = {},
    onRenameStageProject: (projectId: String, newName: String) -> Unit = { _, _ -> },
    onDuplicateStageProject: (String) -> Unit = {},
    onToggleFavStageProject: (String) -> Unit = {},
    onAssociateStageTour: (projectId: String, tourId: String?) -> Unit = { _, _ -> },
    onDeleteStageProject: (String) -> Unit = {},
    onJumpToAllTicket: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    val stageCatalog = catalogs.stageCatalog
    val design = gameState.stageDesign
    var stageViewMode by remember { mutableStateOf("home") } // "home" | "editor"
    var showTemplatesPicker by remember { mutableStateOf(false) }
    var renamingProjectId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var selectedElementId by remember { mutableStateOf(design.elements.firstOrNull()?.id) }
    var activeCategory by remember { mutableStateOf("structure") }
    var cameraPreset by remember { mutableStateOf(StageCameraPreset.PANO) }
    var presetTrigger by remember { mutableIntStateOf(0) }

    // Keep selection strictly valid whenever the stage design changes
    LaunchedEffect(design.elements) {
        if (selectedElementId != null && design.elements.none { it.id == selectedElementId }) {
            selectedElementId = design.elements.firstOrNull()?.id
        }
    }

    val metrics = remember(design, stageCatalog) {
        TourAndStageEngine.computeStageMetrics(design, stageCatalog)
    }
    val paletteSeed = stageCatalog.palettes.firstOrNull { it.id == design.paletteId }
    val accentCol = parseHexColor(paletteSeed?.accent ?: "#38BDF8", p.accentSky)

    val projects = remember(gameState.stageProjects, design) {
        if (gameState.stageProjects.isNotEmpty()) {
            gameState.stageProjects
        } else {
            listOf(
                SavedStageProject(
                    id = gameState.activeStageProjectId.ifBlank { "stg_active" },
                    design = design,
                    isFavorite = true,
                    associatedTourId = gameState.tours.firstOrNull()?.id,
                    updatedDay = gameState.artist.dayOffset
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode Switcher: Accueil AllStage <-> Éditeur 3D OpenGL ES 3.0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(p.glassSubtleBg)
                .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("home" to "Accueil AllStage", "editor" to "Éditeur 3D (GLES 3.0)").forEach { (id, lbl) ->
                val sel = stageViewMode == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (sel) accentCol else Color.Transparent)
                        .clickable { stageViewMode = id }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        lbl,
                        color = if (sel) Color.White else p.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (stageViewMode == "home") {
            // Header + "+ Nouveau" button
            LiquidGlassCard(cornerRadius = 22.dp, highlighted = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("AllStage · Scénographie 3D", color = p.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Moteur 3D OpenGL ES 3.0 · 54 modules & tournées", color = p.textSecondary, fontSize = 11.sp)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentCol)
                            .clickable {
                                onCreateBlankStage()
                                stageViewMode = "editor"
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StarzIcon("plus", Color.White, size = 13.dp, strokeWidthDp = 2.6f)
                        Text("Nouveau", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // 4 KPI Counters: Créées | Modules | En tournée | Favoris
            val totalModules = projects.sumOf { it.design.elements.size }.coerceAtLeast(design.elements.size)
            val onTourCount = projects.count { it.associatedTourId != null }
            val favCount = projects.count { it.isFavorite }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Créées" to "${projects.size}",
                    "Modules" to "$totalModules",
                    "En tournée" to "$onTourCount",
                    "Favoris" to "$favCount"
                ).forEach { (lbl, valTxt) ->
                    LiquidGlassSubtleCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(valTxt, color = accentCol, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text(lbl, color = p.textMuted, fontSize = 9.5.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Création rapide: Scène vierge | Modèle de départ | Modules réutilisables
            Text("Création rapide", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    onClick = {
                        onCreateBlankStage()
                        stageViewMode = "editor"
                    },
                    contentPadding = PaddingValues(11.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StarzIcon("plus", accentCol, size = 18.dp)
                        Text("Scène vierge", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Plateau nu 3D", color = p.textMuted, fontSize = 10.sp)
                    }
                }
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    priority = showTemplatesPicker,
                    onClick = { showTemplatesPicker = !showTemplatesPicker },
                    contentPadding = PaddingValues(11.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StarzIcon("layers", p.accentPrimary, size = 18.dp)
                        Text("Modèle de départ", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${stageCatalog.templates.size} scènes types", color = p.textMuted, fontSize = 10.sp)
                    }
                }
            }

            if (showTemplatesPicker) {
                LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Choisir un modèle de départ", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            stageCatalog.templates.forEach { tpl ->
                                LiquidGlassSubtleCard(
                                    cornerRadius = 14.dp,
                                    onClick = {
                                        onCreateTemplateStage(tpl.id)
                                        showTemplatesPicker = false
                                        stageViewMode = "editor"
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Column {
                                        Text(tpl.name, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(tpl.description, color = p.textMuted, fontSize = 9.5.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Modules réutilisables
            Text("Modules réutilisables", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Portique Truss Pro", "truss", "#38BDF8"),
                    Triple("Mur LED Monumental", "screen_monumental", "#A855F7"),
                    Triple("Scène 360° Arena", "ring_stage", "#10B981")
                ).forEach { (lbl, shapeKey, colHex) ->
                    LiquidGlassSubtleCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            val catItem = stageCatalog.elements.firstOrNull { it.shape == shapeKey } ?: stageCatalog.elements.firstOrNull()
                            if (catItem != null) {
                                val inst = StageElementInstance(
                                    id = "el_${UUID.randomUUID().toString().take(6)}",
                                    type = catItem.type,
                                    category = catItem.category,
                                    label = lbl,
                                    x = 0f,
                                    y = if (catItem.category == "screen") 2.8f else 0f,
                                    z = 0f,
                                    w = catItem.w, h = catItem.h, d = catItem.d,
                                    colorHex = colHex,
                                    material = catItem.material,
                                    shape = catItem.shape
                                )
                                selectedElementId = inst.id
                                onUpdateStage(design.copy(elements = design.elements + inst))
                            }
                            stageViewMode = "editor"
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StarzIcon("cube", parseHexColor(colHex, accentCol), size = 14.dp)
                            Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Projets récents
            Text("Projets récents (${projects.size})", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
            projects.forEach { proj ->
                val projMetrics = remember(proj.design, stageCatalog) {
                    TourAndStageEngine.computeStageMetrics(proj.design, stageCatalog)
                }
                val elems = proj.design.elements
                val spanW = if (elems.isEmpty()) 12 else (((elems.maxOf { it.x + it.w / 2f } - elems.minOf { it.x - it.w / 2f })).roundToInt().coerceAtLeast(8))
                val spanD = if (elems.isEmpty()) 8 else (((elems.maxOf { it.z + it.d / 2f } - elems.minOf { it.z - it.d / 2f })).roundToInt().coerceAtLeast(6))
                val spanH = if (elems.isEmpty()) 6 else ((elems.maxOf { it.y + it.h }).roundToInt().coerceAtLeast(5))
                val isRenaming = renamingProjectId == proj.id

                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    highlighted = proj.id == gameState.activeStageProjectId,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StarzGeneratedArtwork(
                                seed = "stg_card_${proj.id}_${proj.design.name}",
                                title = proj.design.name,
                                subtitle = "${elems.size} mod.",
                                kind = ArtworkKind.BACKSTAGE,
                                accentHex = stageCatalog.palettes.firstOrNull { it.id == proj.design.paletteId }?.accent ?: "#38BDF8",
                                widthPx = 220,
                                heightPx = 160,
                                modifier = Modifier
                                    .size(width = 76.dp, height = 58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        proj.design.name,
                                        color = p.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (proj.associatedTourId != null) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(p.accentEmerald.copy(alpha = 0.22f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("En tournée", color = p.accentEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                                Text(
                                    "${Lot1Catalog.formatCurrencyEuro(projMetrics.totalBudget)} · ${spanW}×${spanD}×${spanH} m · ${elems.size} modules",
                                    color = p.textMuted,
                                    fontSize = 10.5.sp
                                )
                            }
                            StarzIcon(
                                "star",
                                if (proj.isFavorite) Color(0xFFFACC15) else p.textMuted,
                                size = 20.dp,
                                modifier = Modifier.clickable { onToggleFavStageProject(proj.id) }
                            )
                        }

                        if (isRenaming) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 12.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                                    BasicTextField(
                                        value = renameDraft,
                                        onValueChange = { renameDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(accentCol),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accentCol)
                                        .clickable {
                                            onRenameStageProject(proj.id, renameDraft)
                                            renamingProjectId = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text("OK", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        // Actions row: Ouvrir | Renommer | Dupliquer | Associer | Supprimer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accentCol)
                                    .clickable {
                                        onOpenStageProject(proj.id)
                                        stageViewMode = "editor"
                                    }
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Text("Ouvrir", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            listOf(
                                "Renommer" to {
                                    renamingProjectId = proj.id
                                    renameDraft = proj.design.name
                                },
                                "Dupliquer" to { onDuplicateStageProject(proj.id) },
                                (if (proj.associatedTourId != null) "Dissocier" else "Associer") to {
                                    onAssociateStageTour(proj.id, gameState.tours.firstOrNull()?.id)
                                }
                            ).forEach { (actLbl, actFn) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.glassSubtleBg)
                                        .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(999.dp))
                                        .clickable { actFn() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(actLbl, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (projects.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.accentRose.copy(alpha = 0.16f))
                                        .clickable { onDeleteStageProject(proj.id) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("Supprimer", color = p.accentRose, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Real-time 100% Native OpenGL ES 3.0 Stage Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF060913))
                .border(1.dp, p.glassBorder, RoundedCornerShape(24.dp))
        ) {
            AllStage3dViewport(
                design = design,
                catalog = stageCatalog,
                selectedId = selectedElementId,
                cameraPreset = cameraPreset,
                presetTrigger = presetTrigger,
                graphics = gameState.graphicsSettings,
                onSelectElement = { hitId ->
                    if (hitId != null) selectedElementId = hitId
                },
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "3D · ${design.elements.size} élém. · Impact ${metrics.visualImpact}",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.accentPrimary.copy(alpha = 0.88f))
                    .clickable { onJumpToAllTicket() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("Utiliser → AllTicket", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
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

        // 6 Orbital Camera Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StageCameraPreset.entries.forEach { preset ->
                val active = cameraPreset == preset
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    priority = active,
                    onClick = {
                        cameraPreset = preset
                        presetTrigger += 1
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = preset.label,
                        color = if (active) accentCol else p.textPrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Element selection strip so user can pick precisely what the preview shows
        if (design.elements.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                design.elements.forEach { el ->
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        priority = el.id == selectedElementId,
                        onClick = { selectedElementId = el.id },
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(el.label, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Metrics row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(10.dp)) {
                Column {
                    Text(Lot1Catalog.formatCurrencyEuro(metrics.totalBudget), color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text("Budget scène", color = p.textMuted, fontSize = 10.sp)
                }
            }
            LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = PaddingValues(10.dp)) {
                Column {
                    Text("${metrics.totalCrew} tech", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${metrics.totalPowerKw.roundToInt()} kW", color = p.textMuted, fontSize = 10.sp)
                }
            }
        }

        // Templates
        Text("Templates (${stageCatalog.templates.size})", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(tpl.name, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Environments
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            stageCatalog.showroomEnvs.forEach { env ->
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    priority = design.showroomEnvId == env.id,
                    onClick = { onUpdateStage(design.copy(showroomEnvId = env.id)) },
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(env.label, color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Selected element full 3D inspector (X, Y, Z, Rotation, Color, Material, Duplicate, Delete)
        val selectedEl = design.elements.firstOrNull { it.id == selectedElementId }
        if (selectedEl != null) {
            val updateSelected: (StageElementInstance.() -> StageElementInstance) -> Unit = { transform ->
                val updated = design.elements.map { if (it.id == selectedEl.id) it.transform() else it }
                onUpdateStage(design.copy(elements = updated))
            }
            LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sélection 3D : ${selectedEl.label}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "X ${"%.1f".format(selectedEl.x)} · Y ${"%.1f".format(selectedEl.y)} · Z ${"%.1f".format(selectedEl.z)} · Rot ${selectedEl.rotationDeg.roundToInt()}°",
                                color = p.textMuted,
                                fontSize = 10.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(p.accentSky.copy(alpha = 0.22f))
                                    .clickable {
                                        val dup = selectedEl.copy(
                                            id = "el_${UUID.randomUUID().toString().take(6)}",
                                            x = (selectedEl.x + 2f).coerceIn(-16f, 16f)
                                        )
                                        selectedElementId = dup.id
                                        onUpdateStage(design.copy(elements = design.elements + dup))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                StarzIcon("plus", p.accentSky, size = 14.dp, strokeWidthDp = 2.4f)
                            }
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
                    }

                    // Position X / Y / Z & Rotation Y sliders
                    val sliderCols = SliderDefaults.colors(thumbColor = accentCol, activeTrackColor = accentCol)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("X", color = p.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        Slider(
                            value = selectedEl.x.coerceIn(-16f, 16f),
                            onValueChange = { nx -> updateSelected { copy(x = nx) } },
                            valueRange = -16f..16f,
                            colors = sliderCols,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Y", color = p.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        Slider(
                            value = selectedEl.y.coerceIn(0f, 12f),
                            onValueChange = { ny -> updateSelected { copy(y = ny) } },
                            valueRange = 0f..12f,
                            colors = sliderCols,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Z", color = p.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        Slider(
                            value = selectedEl.z.coerceIn(-12f, 12f),
                            onValueChange = { nz -> updateSelected { copy(z = nz) } },
                            valueRange = -12f..12f,
                            colors = sliderCols,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Rot", color = p.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Slider(
                            value = selectedEl.rotationDeg.coerceIn(0f, 360f),
                            onValueChange = { nr -> updateSelected { copy(rotationDeg = nr) } },
                            valueRange = 0f..360f,
                            colors = sliderCols,
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                    }

                    // Neon color swatches for selected 3D element
                    val neonColors = listOf("#38BDF8", "#A855F7", "#EC4899", "#10B981", "#F59E0B", "#EF4444", "#FFFFFF", "#1E293B")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Couleur", color = p.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        neonColors.forEach { hex ->
                            val isColorSel = selectedEl.colorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(if (isColorSel) 2.5.dp else 1.dp, Color.White.copy(alpha = if (isColorSel) 1f else 0.35f), CircleShape)
                                    .clickable { updateSelected { copy(colorHex = hex) } }
                            )
                        }
                    }

                    // PBR-inspired Material selector
                    val materials = listOf(
                        "matte_dark" to "Mat",
                        "metal_brushed" to "Métal",
                        "chrome_mirror" to "Chrome",
                        "gold_luxe" to "Or",
                        "led_panel" to "LED",
                        "neon_emissive" to "Néon",
                        "glass_acrylic" to "Verre"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        materials.forEach { (matId, matLabel) ->
                            val isMatSel = selectedEl.material == matId
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = isMatSel,
                                onClick = { updateSelected { copy(material = matId) } },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(matLabel, color = if (isMatSel) accentCol else p.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(pal.accent))
                        .border(if (sel) 3.dp else 1.dp, Color.White.copy(alpha = if (sel) 1f else 0.3f), CircleShape)
                        .clickable { onUpdateStage(design.copy(paletteId = pal.id)) }
                )
            }
        }

        // 54-element catalog
        Text("Catalogue (${stageCatalog.elements.size} éléments)", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("structure" to "Struct.", "screen" to "Écrans", "equipment" to "Lum./Son", "decor" to "Décor").forEach { (id, lbl) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = activeCategory == id,
                    onClick = { activeCategory = id },
                    contentPadding = PaddingValues(vertical = 7.dp)
                ) {
                    Text(lbl, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        stageCatalog.elements.filter { it.category == activeCategory }.forEach { item ->
            LiquidGlassSubtleCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 15.dp,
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
                        colorHex = paletteSeed?.accent ?: item.color,
                        material = item.material,
                        shape = item.shape
                    )
                    selectedElementId = inst.id
                    onUpdateStage(design.copy(elements = design.elements + inst))
                },
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${item.crew} tech · ${item.powerKw} kW · Impact +${item.impact}", color = p.textMuted, fontSize = 10.sp)
                    }
                    Text("+ ${Lot1Catalog.formatCurrencyEuro(item.buildCost)}", color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        }
    }
}
