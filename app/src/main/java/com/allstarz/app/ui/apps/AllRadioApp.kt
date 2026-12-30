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
import androidx.compose.foundation.shape.CircleShape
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
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllRadio App:
 * Stations (12 radios w/ live player controls) | Espace Artiste (pitch & stats) | Rotation & Historique.
 */
@Composable
fun AllRadioApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPitchRadio: (stationId: String, songId: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFFF97316)
    val stations = catalogs.appsCatalog.radioStations
    var activeTab by remember { mutableStateOf("stations") }
    var tunedStationId by remember(stations) { mutableStateOf(stations.firstOrNull()?.id ?: "") }
    var isPlaying by remember { mutableStateOf(false) }
    var selectedSongId by remember(gameState.songs) { mutableStateOf(gameState.songs.firstOrNull()?.id ?: "") }

    val tuned = stations.firstOrNull { it.id == tunedStationId }
    val totalAirplay = gameState.songs.sumOf { it.radioAirplay }
    val tabs = listOf(
        AppTabItem("stations", "Stations", "radio"),
        AppTabItem("artist", "Pitcher", "mic"),
        AppTabItem("history", "Rotation", "chart")
    )

    StarzAppChrome(
        title = "AllRadio",
        subtitle = "${stations.size} stations · ${Lot1Catalog.formatCompactNumber(totalAirplay)} passages",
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
            // Tuned radio mini-player
            if (tuned != null) {
                LiquidGlassCard(cornerRadius = 22.dp, highlighted = isPlaying, contentPadding = PaddingValues(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(tuned.color, accent)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tuned.code, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tuned.name} · ${tuned.freq} FM", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                if (isPlaying) "EN DIRECT · ${tuned.genre} · ${tuned.city}" else "En pause · Portée ${Lot1Catalog.formatCompactNumber(tuned.reach)}",
                                color = if (isPlaying) accent else p.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .clickable { isPlaying = !isPlaying },
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon(if (isPlaying) "pause" else "play", Color.White, size = 18.dp)
                        }
                    }
                }
            }

            when (activeTab) {
                "stations" -> {
                    stations.forEach { st ->
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            priority = st.id == tunedStationId,
                            onClick = { tunedStationId = st.id; isPlaying = true },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(st.color, accent)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(st.code, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${st.name} · ${st.city}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${st.type} · ${st.genre} · ${Lot1Catalog.formatCompactNumber(st.reach)}", color = p.textMuted, fontSize = 10.5.sp)
                                }
                                Text(Lot1Catalog.formatCurrencyEuro(st.fee), color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                "artist" -> {
                    if (gameState.songs.isEmpty()) {
                        StarzEmptyState("mic", "Aucun single à pitcher", "Enregistre un titre au Studio pour l'envoyer en radio.", accent)
                    } else {
                        Text("Choisis un titre à envoyer :", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            gameState.songs.take(8).forEach { s ->
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    priority = selectedSongId == s.id,
                                    onClick = { selectedSongId = s.id },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text("${s.title} (${s.quality})", color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        stations.forEach { st ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                onClick = { if (selectedSongId.isNotBlank()) onPitchRadio(st.id, selectedSongId) },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.name, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Min pop. ${st.minPop} · Frais ${Lot1Catalog.formatCurrencyEuro(st.fee)}", color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                    Text("ENVOYER", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (gameState.radioPitches.isEmpty()) {
                        StarzEmptyState("chart", "Aucun passage radio", "Envoie ton premier single depuis l'onglet Pitcher.", accent)
                    } else {
                        gameState.radioPitches.take(25).forEach { rp ->
                            LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rp.songTitle} · ${rp.stationName}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Text("Jour ${rp.dayOffset + 1}", color = p.textMuted, fontSize = 10.sp)
                                    }
                                    Text(
                                        if (rp.accepted) "AJOUTÉ (+${rp.rotationGain})" else "REFUSÉ",
                                        color = if (rp.accepted) p.accentEmerald else p.accentRose,
                                        fontSize = 11.sp,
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
}
