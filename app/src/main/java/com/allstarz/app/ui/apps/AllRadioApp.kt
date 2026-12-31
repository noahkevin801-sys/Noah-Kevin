package com.allstarz.app.ui.apps

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Full Native AllRadio App — Apple Music Radio / TuneIn Editorial Style.
 */
@Composable
fun AllRadioApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPitchRadio: (stationId: String, songId: String) -> Unit
) {
    val appleRed = Color(0xFFFA243C)
    val bgRoot = Color(0xFF0B0B0E)
    val bgCard = Color(0xFF17171D)
    val bgElevated = Color(0xFF212129)
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    val stations = catalogs.appsCatalog.radioStations
    var activeTab by remember { mutableStateOf("live") } // live | pitch | history
    var genreFilter by remember { mutableStateOf("Toutes") }
    var tunedStationId by remember(stations) { mutableStateOf(stations.firstOrNull()?.id ?: "") }
    var isPlaying by remember { mutableStateOf(true) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var selectedSongId by remember(gameState.songs) { mutableStateOf(gameState.songs.firstOrNull()?.id ?: "") }

    val tuned = stations.firstOrNull { it.id == tunedStationId } ?: stations.firstOrNull()
    val totalAirplay = gameState.songs.sumOf { it.radioAirplay }

    val categories = listOf("Toutes", "Hip-Hop", "Afro", "Pop", "Hits mondiaux", "Underground")
    val filteredStations = remember(stations, genreFilter) {
        if (genreFilter == "Toutes") stations
        else {
            val matches = stations.filter { st ->
                val g = "${st.genre} ${st.type} ${st.name}".lowercase()
                when (genreFilter) {
                    "Hip-Hop" -> g.contains("rap") || g.contains("hip") || g.contains("trap") || g.contains("urban")
                    "Afro" -> g.contains("afro") || g.contains("amapiano") || g.contains("world")
                    "Pop" -> g.contains("pop") || g.contains("r&b") || g.contains("mainstream")
                    "Hits mondiaux" -> g.contains("hit") || g.contains("global") || g.contains("top") || g.contains("national")
                    else -> g.contains("under") || g.contains("ind") || g.contains("electro") || g.contains("alt")
                }
            }
            matches.ifEmpty { stations }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "radioEq")
    val eqPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Apple Music Radio Header
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(bgElevated)
                            .border(1.dp, borderSubtle, CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("back", Color.White, size = 16.dp)
                    }
                    Text(
                        text = "Radio",
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.6).sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(appleRed.copy(alpha = 0.16f))
                        .border(1.dp, appleRed.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .clickable { activeTab = "pitch" }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Soumettre un titre",
                        color = appleRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "En direct • Stations mondiales · ${Lot1Catalog.formatCompactNumber(totalAirplay)} passages" + if (isOnline) " · Synchro" else "",
                color = Color(0xFF9A9AA6),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Main Scrollable Content
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (activeTab) {
                "live" -> {
                    // Featured Beats 1 / Apple Music 1 Hero Card
                    if (tuned != null) {
                        val stationColor = parseHexColor(tuned.color, appleRed)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            stationColor.copy(alpha = 0.92f),
                                            Color(0xFF1A1220),
                                            Color(0xFF101016)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                .clickable { showFullPlayer = !showFullPlayer }
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(appleRed)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "LIVE",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp
                                            )
                                        }
                                        Text(
                                            text = "En direct maintenant",
                                            color = Color.White.copy(alpha = 0.82f),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Animated Radio Waveform
                                    Canvas(modifier = Modifier.size(width = 34.dp, height = 18.dp)) {
                                        val barCount = 5
                                        val gap = size.width / barCount
                                        for (i in 0 until barCount) {
                                            val amp = if (isPlaying) {
                                                0.35f + 0.6f * kotlin.math.abs(kotlin.math.sin((eqPhase + i * 0.9f).toDouble())).toFloat()
                                            } else 0.25f
                                            val h = size.height * amp
                                            drawRoundRect(
                                                color = Color.White,
                                                topLeft = Offset(i * gap + 1.5f, (size.height - h) / 2f),
                                                size = Size(gap * 0.56f, h),
                                                cornerRadius = CornerRadius(4f, 4f)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Square station cover badge
                                    Box(
                                        modifier = Modifier
                                            .size(if (showFullPlayer) 96.dp else 78.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.Black.copy(alpha = 0.35f))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = tuned.code,
                                                color = Color.White,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "${tuned.freq} FM",
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = tuned.name,
                                            color = Color.White,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${tuned.city} · ${tuned.genre}",
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${Lot1Catalog.formatCompactNumber(tuned.reach)} auditeurs connectés",
                                            color = Color.White.copy(alpha = 0.65f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                // Full-width Play / Pause button bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White)
                                        .clickable { isPlaying = !isPlaying }
                                        .padding(vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StarzIcon(
                                        name = if (isPlaying) "pause" else "play",
                                        tint = Color.Black,
                                        size = 17.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isPlaying) "Mettre en pause" else "Écouter en direct",
                                        color = Color.Black,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    // Thematic Category Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = genreFilter == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) appleRed else bgCard)
                                    .border(1.dp, if (selected) appleRed else borderSubtle, RoundedCornerShape(999.dp))
                                    .clickable { genreFilter = cat }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = cat,
                                    color = if (selected) Color.White else Color(0xFFC5C5D2),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Horizontal Carousel of Thematic Stations
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Stations par genre",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${filteredStations.size} radios",
                                color = Color(0xFF9A9AA6),
                                fontSize = 11.5.sp
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            filteredStations.forEach { st ->
                                val stColor = parseHexColor(st.color, appleRed)
                                val selected = st.id == tunedStationId
                                Column(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clickable {
                                            tunedStationId = st.id
                                            isPlaying = true
                                        },
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(126.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(stColor, stColor.copy(alpha = 0.55f), Color(0xFF141419))
                                                )
                                            )
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .padding(11.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${st.freq} FM",
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(appleRed)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = st.code,
                                                color = Color.White,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "${Lot1Catalog.formatCompactNumber(st.reach)} aud.",
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = st.name,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${st.genre} · ${st.city}",
                                        color = Color(0xFF8E8E98),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Recent Player Radio Rotations + CTA
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tes passages radio récents",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Voir tout",
                                color = appleRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { activeTab = "history" }
                            )
                        }

                        if (gameState.radioPitches.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Aucun passage en rotation",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Soumets un single aux programmateurs pour décrocher tes premières rotations FM.",
                                        color = Color(0xFF9A9AA6),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            gameState.radioPitches.take(4).forEach { rp ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bgCard)
                                        .border(1.dp, borderSubtle, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 13.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rp.songTitle,
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${rp.stationName} · Jour ${rp.dayOffset + 1}",
                                            color = Color(0xFF8E8E98),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (rp.accepted) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFEF4444).copy(alpha = 0.16f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (rp.accepted) "AJOUTÉ +${rp.rotationGain}" else "REFUSÉ",
                                            color = if (rp.accepted) Color(0xFF34D399) else Color(0xFFF87171),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        // Prominent Apple Music Red Pitch CTA
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(appleRed)
                                .clickable { activeTab = "pitch" }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Soumettre un titre aux radios",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                "pitch" -> {
                    Text(
                        text = "Envoyer un single en programmation",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (gameState.songs.isEmpty()) {
                        StarzEmptyState("mic", "Aucun single à pitcher", "Enregistre un titre au Studio pour l'envoyer en radio.", appleRed)
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gameState.songs.take(10).forEach { s ->
                                val selected = selectedSongId == s.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) appleRed else bgCard)
                                        .border(1.dp, if (selected) appleRed else borderSubtle, RoundedCornerShape(999.dp))
                                        .clickable { selectedSongId = s.id }
                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${s.title} (${s.quality})",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        stations.forEach { st ->
                            val stColor = parseHexColor(st.color, appleRed)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                    .clickable { if (selectedSongId.isNotBlank()) onPitchRadio(st.id, selectedSongId) }
                                    .padding(13.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(stColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(st.code, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${st.name} · ${st.freq} FM", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Min pop. ${st.minPop} · Frais ${Lot1Catalog.formatCurrencyEuro(st.fee)} · ${st.genre}",
                                        color = Color(0xFF9A9AA6),
                                        fontSize = 11.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(appleRed.copy(alpha = 0.18f))
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text("ENVOYER", color = appleRed, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    Text(
                        text = "Historique de rotation",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (gameState.radioPitches.isEmpty()) {
                        StarzEmptyState("chart", "Aucun passage radio", "Envoie ton premier single depuis l'onglet Soumettre.", appleRed)
                    } else {
                        gameState.radioPitches.take(30).forEach { rp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(15.dp))
                                    .padding(13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rp.songTitle} · ${rp.stationName}", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Text("Jour ${rp.dayOffset + 1}", color = Color(0xFF8E8E98), fontSize = 11.sp)
                                }
                                Text(
                                    text = if (rp.accepted) "AJOUTÉ (+${rp.rotationGain})" else "REFUSÉ",
                                    color = if (rp.accepted) Color(0xFF34D399) else Color(0xFFF87171),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Apple Music Radio Bottom Tab Bar
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(Color(0xFF131317))
                .border(1.dp, borderSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                Triple("live", "En direct", "radio"),
                Triple("pitch", "Soumettre", "mic"),
                Triple("history", "Rotation", "chart")
            ).forEach { (id, label, icon) ->
                val active = activeTab == id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activeTab = id }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StarzIcon(icon, if (active) appleRed else Color(0xFF8E8E98), size = 19.dp)
                    Text(
                        text = label,
                        color = if (active) appleRed else Color(0xFF8E8E98),
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
