package com.allstarz.app.ui.studio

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioData
import com.allstarz.app.core.engine.StudioEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.CollabRequestRecord
import com.allstarz.app.core.model.ProjectRecord
import com.allstarz.app.core.model.SongRecord
import com.allstarz.app.ui.lot1.Lot1Catalog
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToLong

internal data class StudioDateParts(
    val weekday: String,
    val dayNum: Int,
    val monthLabel: String,
    val year: Int,
    val fullLabel: String,
    val shortLabel: String
)

internal fun getStudioDateParts(dayOffset: Int): StudioDateParts {
    val months = listOf("Janvier", "Février", "Mars", "Avril", "Mai", "Juin", "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre")
    val weekdays = listOf("Dimanche", "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi")
    val cal = Calendar.getInstance().apply {
        set(2028, Calendar.FEBRUARY, 12, 12, 0, 0)
        add(Calendar.DAY_OF_MONTH, max(0, dayOffset))
    }
    val wd = weekdays[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    val d = cal.get(Calendar.DAY_OF_MONTH)
    val m = months[cal.get(Calendar.MONTH).coerceIn(0, 11)]
    val y = cal.get(Calendar.YEAR)
    return StudioDateParts(
        weekday = wd,
        dayNum = d,
        monthLabel = m,
        year = y,
        fullLabel = "$wd $d $m $y",
        shortLabel = "${wd.take(3)} $d ${m.take(4)}"
    )
}

@Composable
internal fun StudioSubViewScaffold(
    title: String,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val p = LocalStarzPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassCard(
                    modifier = Modifier.size(42.dp),
                    cornerRadius = 999.dp,
                    onClick = onBack,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        StarzIcon("back", p.textPrimary, size = 18.dp, strokeWidthDp = 2.3f)
                    }
                }
                Text(
                    text = title,
                    color = p.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailingAction?.invoke()
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

/**
 * ✏️ "Singles écrits" screen: lists written unrecorded songs (`status == "written"`),
 * provides a `+` button to write a new single, and lets the player record each written track into "Enregistrés".
 */
@Composable
internal fun WrittenSinglesScreen(
    gameState: AllStarzGameState,
    onBack: () -> Unit,
    onStartWriteSingle: () -> Unit,
    onRecordWrittenSingle: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val writtenSongs = gameState.songs.filter { it.status == "written" }
    var activeSongId by remember { mutableStateOf("") }
    var recordedBanner by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val activeSong = writtenSongs.firstOrNull { it.id == activeSongId }

    StudioSubViewScaffold(
        title = "Singles écrits",
        onBack = onBack,
        trailingAction = {
            LiquidGlassCard(
                modifier = Modifier.size(40.dp),
                cornerRadius = 999.dp,
                highlighted = true,
                onClick = onStartWriteSingle,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    StarzIcon("plus", p.textPrimary, size = 20.dp, strokeWidthDp = 2.5f)
                }
            }
        }
    ) {
        if (recordedBanner != null) {
            val (recTitle, recQ) = recordedBanner!!
            LiquidGlassSubtleCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                priority = true,
                contentPadding = PaddingValues(13.dp)
            ) {
                Text(
                    text = "« $recTitle » enregistré · Qualité $recQ/100 (0 énergie). Disponible dans Enregistrés !",
                    color = p.accentEmerald,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (activeSong != null) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioCoverArtwork(
                            coverUri = activeSong.coverUri,
                            coverColorHex = activeSong.coverColorHex,
                            title = activeSong.title,
                            modifier = Modifier.size(66.dp),
                            cornerRadiusDp = 16
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(activeSong.title, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${StudioData.getGenrePill(activeSong.genreId).label} · ${StudioData.formatDurationMMSS(activeSong.durationSec)}",
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                            Text("Qualité estimée : ${activeSong.quality}/100", color = p.accentSky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (activeSong.themes.isNotEmpty()) {
                        SummaryChip("Thèmes : ${activeSong.themes.joinToString(", ")}")
                    }
                    if (activeSong.featuringName.isNotBlank()) {
                        SummaryChip("Collaboration : feat. ${activeSong.featuringName}")
                    }
                    if (activeSong.lyrics.isNotBlank()) {
                        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                            Text(activeSong.lyrics, color = p.textSecondary, fontSize = 12.5.sp)
                        }
                    } else {
                        Text("Aucune parole ajoutée (optionnel).", color = p.textMuted, fontSize = 12.sp)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.accentPrimary)
                            .clickable {
                                recordedBanner = activeSong.title to activeSong.quality
                                onRecordWrittenSingle(activeSong.id)
                                activeSongId = ""
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Enregistrer au studio · 0 énergie", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 999.dp,
                        onClick = { activeSongId = "" },
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text("Retour à la liste", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        } else if (writtenSongs.isEmpty()) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(24.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Aucun single écrit en attente", color = p.textSecondary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Appuie sur + en haut à droite pour écrire un morceau.", color = p.textMuted, fontSize = 12.5.sp, textAlign = TextAlign.Center)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.accentPrimary)
                            .clickable(onClick = onStartWriteSingle)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text("Écrire un single", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        } else {
            writtenSongs.forEach { song ->
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    onClick = {
                        recordedBanner = null
                        activeSongId = song.id
                    },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioCoverArtwork(
                            coverUri = song.coverUri,
                            coverColorHex = song.coverColorHex,
                            title = song.title,
                            modifier = Modifier.size(50.dp),
                            cornerRadiusDp = 14
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(song.title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${StudioData.getGenrePill(song.genreId).label} · ${song.quality}/100", color = p.textMuted, fontSize = 11.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentPrimary.copy(alpha = 0.22f))
                                .border(1.dp, p.accentPrimary.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                                .clickable {
                                    recordedBanner = song.title to song.quality
                                    onRecordWrittenSingle(song.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("Enregistrer", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 🎤 "Enregistrés" screen: lists recorded unpublished songs (`status != "written" && !released`),
 * shows quality score (e.g. `72/100`), OPTION A - PUBLIER (`Publier maintenant`, `Choisir une date`, green `Publier le single`),
 * and OPTION B - ALBUM (blue `Garder pour un album`).
 */
@Composable
internal fun RecordedSinglesScreen(
    gameState: AllStarzGameState,
    onBack: () -> Unit,
    onReleaseSingle: (songId: String, scheduledDay: Int, platforms: List<String>) -> Unit,
    onToggleReserveForAlbum: (String) -> Unit,
    onUpgradeMixMaster: (String, String) -> Unit
) {
    val p = LocalStarzPalette.current
    val recorded = gameState.songs.filter { !it.released && it.status != "written" }
    var activeSongId by remember { mutableStateOf("") }
    var releaseMode by remember { mutableStateOf("now") } // "now" | "schedule"
    var scheduledDay by remember { mutableStateOf(gameState.artist.dayOffset + 2) }
    val activeSong = recorded.firstOrNull { it.id == activeSongId }

    StudioSubViewScaffold(title = "Enregistrés", onBack = onBack) {
        if (activeSong != null) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioCoverArtwork(
                            coverUri = activeSong.coverUri,
                            coverColorHex = activeSong.coverColorHex,
                            title = activeSong.title,
                            modifier = Modifier.size(66.dp),
                            cornerRadiusDp = 16
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(activeSong.title, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${StudioData.getGenrePill(activeSong.genreId).label} · ${activeSong.quality}/100",
                                color = p.accentSky,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (activeSong.reservedForAlbum) {
                                Text("Gardé pour un album", color = p.accentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (activeSong.scheduledDay > gameState.artist.dayOffset) {
                                Text("Planifié : ${getStudioDateParts(activeSong.scheduledDay).fullLabel}", color = p.accentEmerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Mix/Master booster shortcut
                    if (activeSong.mixTier != "premium") {
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            onClick = { onUpgradeMixMaster(activeSong.id, "professionnel") },
                            contentPadding = PaddingValues(11.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Améliorer Mix & Master Pro", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text("760 €", color = p.accentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    // OPTION A - PUBLIER
                    LiquidGlassSubtleCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("OPTION A - PUBLIER", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("now" to "Publier maintenant", "schedule" to "Choisir une date").forEach { (id, label) ->
                                    val sel = releaseMode == id
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 999.dp,
                                        priority = sel,
                                        onClick = { releaseMode = id },
                                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (sel) p.textPrimary else p.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (releaseMode == "schedule") {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    (1..7).forEach { stepIdx ->
                                        val off = gameState.artist.dayOffset + stepIdx * 2
                                        val parts = getStudioDateParts(off)
                                        val sel = scheduledDay == off
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 16.dp,
                                            priority = sel,
                                            onClick = { scheduledDay = off },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(parts.shortLabel, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF10B981))
                                    .clickable {
                                        val targetDay = if (releaseMode == "schedule") scheduledDay else -1
                                        onReleaseSingle(activeSong.id, targetDay, listOf("alltify", "allmusic", "allcloud", "allradio"))
                                        activeSongId = ""
                                    }
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (releaseMode == "schedule") "Planifier la sortie" else "Publier le single",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // OPTION B - ALBUM
                    LiquidGlassSubtleCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("OPTION B - ALBUM", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF2563EB))
                                    .clickable {
                                        onToggleReserveForAlbum(activeSong.id)
                                    }
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (activeSong.reservedForAlbum) "Retirer la réserve album" else "Garder pour un album",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 999.dp,
                        onClick = { activeSongId = "" },
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text("Retour à la liste", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        } else if (recorded.isEmpty()) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(24.dp)) {
                Text(
                    text = "Aucun single enregistré disponible. Enregistre d'abord un titre depuis Singles écrits.",
                    color = p.textMuted,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            recorded.forEach { song ->
                val tag = when {
                    song.scheduledDay > gameState.artist.dayOffset -> "Planifié"
                    song.reservedForAlbum -> "Pour album"
                    else -> "Prêt"
                }
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    onClick = { activeSongId = song.id },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioCoverArtwork(
                            coverUri = song.coverUri,
                            coverColorHex = song.coverColorHex,
                            title = song.title,
                            modifier = Modifier.size(50.dp),
                            cornerRadiusDp = 14
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(song.title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${StudioData.getGenrePill(song.genreId).label} · ${song.quality}/100", color = p.accentSky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(tag, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 📣 "Promotion" screen: displays player balance top-right, released singles with streams,
 * and clicking "Promouvoir" opens real promo campaigns, Music Video shoot, and AllRadio pitch.
 */
@Composable
internal fun PromotionSinglesScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    initialSongId: String = "",
    onBack: () -> Unit,
    onShootVideo: (String) -> Unit,
    onLaunchPromo: (String, String) -> Unit,
    onPitchRadio: (stationId: String, songId: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val releasedSongs = gameState.songs.filter { it.released }
    var activeSongId by remember { mutableStateOf(initialSongId) }
    val activeSong = releasedSongs.firstOrNull { it.id == activeSongId }

    StudioSubViewScaffold(
        title = "Promotion",
        onBack = onBack,
        trailingAction = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.accentEmerald.copy(alpha = 0.18f))
                    .border(1.dp, p.accentEmerald.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = Lot1Catalog.formatCurrencyEuro(gameState.artist.cash),
                    color = p.accentEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    ) {
        if (activeSong != null) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioCoverArtwork(
                            coverUri = activeSong.coverUri,
                            coverColorHex = activeSong.coverColorHex,
                            title = activeSong.title,
                            modifier = Modifier.size(64.dp),
                            cornerRadiusDp = 16
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(activeSong.title, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            val sales = max(activeSong.digitalSales, activeSong.totalStreams / 140L)
                            Text(
                                "${Lot1Catalog.formatCompactNumber(activeSong.totalStreams)} streams · ${Lot1Catalog.formatCompactNumber(sales)} ventes",
                                color = p.accentSky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text("CAMPAGNES DE PROMOTION", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    StudioData.PROMO_METHODS.forEach { pm ->
                        val active = pm.id in activeSong.promoMethods
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            priority = active,
                            onClick = { onLaunchPromo(activeSong.id, pm.id) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(pm.label, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${pm.desc} · +${pm.streamBoostPct}% streams", color = p.textMuted, fontSize = 11.sp)
                                }
                                Text(
                                    if (active) "ACTIF" else Lot1Catalog.formatCurrencyEuro(pm.cost),
                                    color = if (active) p.accentEmerald else p.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Text("CLIP VIDÉO", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    if (activeSong.hasClip) {
                        SummaryChip("Clip vidéo officiel déjà publié !")
                    } else {
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            onClick = { onShootVideo(activeSong.id) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Tourner un clip officiel HD", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("+25% multiplicateur streams & viralité", color = p.textMuted, fontSize = 11.sp)
                                }
                                Text("1 400 €", color = p.accentSky, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    val stations = catalogs.appsCatalog.radioStations.take(3)
                    if (stations.isNotEmpty()) {
                        Text("ALLRADIO", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        stations.forEach { st ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                onClick = { onPitchRadio(st.id, activeSong.id) },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${st.name} (${st.freq})", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("${st.genre} · ${st.type}", color = p.textMuted, fontSize = 11.sp)
                                    }
                                    Text(Lot1Catalog.formatCurrencyEuro(st.fee), color = p.accentAmber, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 999.dp,
                        onClick = { activeSongId = "" },
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text("Retour à la liste", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        } else if (releasedSongs.isEmpty()) {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(24.dp)) {
                Text(
                    text = "Aucun morceau publié éligible. Publie d'abord un single depuis Enregistrés.",
                    color = p.textMuted,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            releasedSongs.forEach { song ->
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    onClick = { activeSongId = song.id },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioCoverArtwork(
                            coverUri = song.coverUri,
                            coverColorHex = song.coverColorHex,
                            title = song.title,
                            modifier = Modifier.size(50.dp),
                            cornerRadiusDp = 14
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(song.title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${Lot1Catalog.formatCompactNumber(song.totalStreams)} streams · ${StudioData.getGenrePill(song.genreId).label}", color = p.textMuted, fontSize = 11.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentPrimary)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("Promouvoir", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full Collaborations Screen matching Studio 2.1.3:
 * Tabs: Envoyer | Reçues | Envoyées | Confirmées | Historique
 */
@Composable
internal fun StudioCollaborationsScreen(
    gameState: AllStarzGameState,
    onEnsureSeeded: () -> Unit,
    onSendCollab: (
        artistId: String,
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revenueSplit: Int,
        rightsSplit: Int,
        versesCount: Int,
        conditions: String,
        conceptNote: String
    ) -> Unit,
    onRespondCollab: (reqId: String, accept: Boolean, acceptCounter: Boolean) -> Unit,
    onConfirmCollab: (String) -> Unit,
    onCounterCollab: (reqId: String, fee: Long, revSplit: Int, rightsSplit: Int, verses: Int) -> Unit,
    onCancelCollab: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    LaunchedEffect(Unit) { onEnsureSeeded() }

    var activeTab by remember { mutableStateOf("send") } // send | received | sent | confirmed | history
    var search by remember { mutableStateOf("") }
    var selectedArtistId by remember { mutableStateOf("") }
    var trackMode by remember { mutableStateOf("future") } // future | existing
    var selectedSongId by remember { mutableStateOf(gameState.songs.firstOrNull()?.id ?: "") }
    var futureTitle by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("1200") }
    var revText by remember { mutableStateOf("40") }
    var rightsText by remember { mutableStateOf("40") }
    var versesText by remember { mutableStateOf("1") }
    var conditions by remember { mutableStateOf("Crédit officiel en featuring & validation commune.") }
    var conceptNote by remember { mutableStateOf("") }

    var counterOpenId by remember { mutableStateOf("") }
    var counterFeeText by remember { mutableStateOf("1200") }
    var counterRevText by remember { mutableStateOf("45") }
    var counterRightsText by remember { mutableStateOf("45") }
    var counterVersesText by remember { mutableStateOf("1") }

    val directory = remember(gameState.rivals, gameState.artistRelations, gameState.collabRequests) {
        StudioEngine.getCollabDirectory(gameState)
    }

    StudioSubViewScaffold(
        title = "Collaborations",
        onBack = onBack,
        trailingAction = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.accentEmerald.copy(alpha = 0.18f))
                    .border(1.dp, p.accentEmerald.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(Lot1Catalog.formatCurrencyEuro(gameState.artist.cash), color = p.accentEmerald, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    ) {
        val tabs = listOf(
            "send" to "Envoyer",
            "received" to "Reçues",
            "sent" to "Envoyées",
            "confirmed" to "Confirmées",
            "history" to "Historique"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { (id, label) ->
                val count = when (id) {
                    "received" -> gameState.collabRequests.count { it.direction == "incoming" && it.status !in listOf("confirmed", "refused", "cancelled") }
                    "sent" -> gameState.collabRequests.count { it.direction == "outgoing" && it.status !in listOf("confirmed", "refused", "cancelled") }
                    "confirmed" -> gameState.collabRequests.count { it.status == "confirmed" }
                    else -> 0
                }
                val text = if (count > 0) "$label ($count)" else label
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    priority = activeTab == id,
                    onClick = {
                        activeTab = id
                        counterOpenId = ""
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = text,
                        color = if (activeTab == id) p.textPrimary else p.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (activeTab == "send") {
            LiquidGlassSubtleCard(cornerRadius = 999.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarzIcon("search", p.textMuted, size = 16.dp)
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(p.accentPrimary),
                        decorationBox = { inner ->
                            if (search.isEmpty()) Text("Rechercher un artiste ou un genre...", color = p.textMuted, fontSize = 13.sp)
                            inner()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val q = search.trim().lowercase()
            val filtered = directory.filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.genreLabel.lowercase().contains(q)
            }.take(14)

            val picked = directory.firstOrNull { it.id == selectedArtistId }

            filtered.forEach { artist ->
                val isSel = picked?.id == artist.id
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    highlighted = isSel,
                    onClick = {
                        selectedArtistId = artist.id
                        feeText = artist.baseFee.toString()
                    },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(p.accentPrimary.copy(alpha = 0.25f))
                                .border(1.dp, p.accentPrimary.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(artist.name.take(1).uppercase(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(artist.name, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${artist.genreLabel} · Pop ${artist.popularity} · Affinité ${artist.relationScore}/100 · ${artist.collabCount} collab(s)",
                                color = p.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(Lot1Catalog.formatCurrencyEuro(artist.baseFee), color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (picked != null) {
                LiquidGlassCard(cornerRadius = 24.dp, highlighted = true, contentPadding = PaddingValues(15.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${picked.name} (${picked.handle})", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text(picked.bio, color = p.textMuted, fontSize = 12.sp)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiBox("Popularité", "${picked.popularity}", Modifier.weight(1f))
                            KpiBox("Affinité", "${picked.relationScore}/100", Modifier.weight(1f))
                            KpiBox("Cachet réf.", Lot1Catalog.formatCurrencyEuro(picked.baseFee), Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("future" to "Morceau futur", "existing" to "Morceau existant").forEach { (id, lbl) ->
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 999.dp,
                                    priority = trackMode == id,
                                    onClick = { trackMode = id },
                                    contentPadding = PaddingValues(vertical = 9.dp)
                                ) {
                                    Text(lbl, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }

                        if (trackMode == "future") {
                            StudioInputField(value = futureTitle, onValueChange = { futureTitle = it }, placeholder = "Idée de titre (optionnel)")
                        } else if (gameState.songs.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                gameState.songs.forEach { s ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 999.dp,
                                        priority = selectedSongId == s.id,
                                        onClick = { selectedSongId = s.id },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(s.title, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Text("Aucun morceau dans ton catalogue.", color = p.textMuted, fontSize = 12.sp)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioNumberField("Cachet (€)", feeText, { feeText = it }, Modifier.weight(1f))
                            StudioNumberField("Revenus (%)", revText, { revText = it }, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioNumberField("Droits (%)", rightsText, { rightsText = it }, Modifier.weight(1f))
                            StudioNumberField("Couplets", versesText, { versesText = it }, Modifier.weight(1f))
                        }

                        StudioInputField(value = conditions, onValueChange = { conditions = it }, placeholder = "Conditions de participation")
                        StudioInputField(value = conceptNote, onValueChange = { conceptNote = it }, placeholder = "Concept / direction (optionnel)")

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentPrimary)
                                .clickable {
                                    onSendCollab(
                                        picked.id,
                                        trackMode,
                                        selectedSongId,
                                        futureTitle,
                                        feeText.toLongOrNull() ?: picked.baseFee,
                                        revText.toIntOrNull() ?: 40,
                                        rightsText.toIntOrNull() ?: 40,
                                        versesText.toIntOrNull() ?: 1,
                                        conditions,
                                        conceptNote
                                    )
                                    activeTab = "sent"
                                }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Envoyer la demande", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        } else {
            val list = gameState.collabRequests.filter { req ->
                when (activeTab) {
                    "received" -> req.direction == "incoming" && req.status !in listOf("confirmed", "refused", "cancelled")
                    "sent" -> req.direction == "outgoing" && req.status !in listOf("confirmed", "refused", "cancelled")
                    "confirmed" -> req.status == "confirmed"
                    else -> true
                }
            }

            if (list.isEmpty()) {
                LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(24.dp)) {
                    Text(
                        text = "Aucune collaboration dans cette section.",
                        color = p.textMuted,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                list.forEach { req ->
                    CollabRequestCard(
                        req = req,
                        showHistory = activeTab == "history" || req.status == "countered" || req.status == "confirmed",
                        counterOpen = counterOpenId == req.id,
                        counterFeeText = counterFeeText,
                        counterRevText = counterRevText,
                        counterRightsText = counterRightsText,
                        counterVersesText = counterVersesText,
                        onCounterFeeChange = { counterFeeText = it },
                        onCounterRevChange = { counterRevText = it },
                        onCounterRightsChange = { counterRightsText = it },
                        onCounterVersesChange = { counterVersesText = it },
                        onAccept = { acceptCounter -> onRespondCollab(req.id, true, acceptCounter) },
                        onRefuse = { onRespondCollab(req.id, false, false) },
                        onConfirm = { onConfirmCollab(req.id) },
                        onCancel = { onCancelCollab(req.id) },
                        onOpenCounter = {
                            counterOpenId = if (counterOpenId == req.id) "" else req.id
                            counterFeeText = (req.counterFee.takeIf { it > 0L } ?: req.feeOffer).toString()
                            counterRevText = (req.counterRevenueSplit.takeIf { it > 0 } ?: req.revenueSplit).toString()
                            counterRightsText = (req.counterRightsSplit.takeIf { it > 0 } ?: req.rightsSplit).toString()
                            counterVersesText = (req.counterVersesCount.takeIf { it > 0 } ?: req.versesCount).toString()
                        },
                        onSendCounter = {
                            onCounterCollab(
                                req.id,
                                counterFeeText.toLongOrNull() ?: req.feeOffer,
                                counterRevText.toIntOrNull() ?: req.revenueSplit,
                                counterRightsText.toIntOrNull() ?: req.rightsSplit,
                                counterVersesText.toIntOrNull() ?: req.versesCount
                            )
                            counterOpenId = ""
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollabRequestCard(
    req: CollabRequestRecord,
    showHistory: Boolean,
    counterOpen: Boolean,
    counterFeeText: String,
    counterRevText: String,
    counterRightsText: String,
    counterVersesText: String,
    onCounterFeeChange: (String) -> Unit,
    onCounterRevChange: (String) -> Unit,
    onCounterRightsChange: (String) -> Unit,
    onCounterVersesChange: (String) -> Unit,
    onAccept: (Boolean) -> Unit,
    onRefuse: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onOpenCounter: () -> Unit,
    onSendCounter: () -> Unit
) {
    val p = LocalStarzPalette.current
    val statusLabel = when (req.status) {
        "incoming_pending" -> "Reçue"
        "accepted_pending_confirm" -> "Prête à confirmer"
        "countered" -> "Contre-offre"
        "confirmed" -> "Confirmée"
        "refused" -> "Refusée"
        "cancelled" -> "Annulée"
        else -> "Envoyée"
    }

    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(req.artistName, color = p.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${req.songTitle} · ${req.artistGenre} · Pop ${req.artistPopularity}", color = p.textMuted, fontSize = 11.5.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.accentPrimary.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(statusLabel, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            SummaryChip("Cachet : ${Lot1Catalog.formatCurrencyEuro(req.feeOffer)} · Rev. ${req.revenueSplit}% · Droits ${req.rightsSplit}% · ${req.versesCount} couplet(s)")

            if (req.counterFee > 0L) {
                SummaryChip("Contre-offre : ${Lot1Catalog.formatCurrencyEuro(req.counterFee)} · Rev. ${req.counterRevenueSplit}% · Droits ${req.counterRightsSplit}%")
            }
            if (req.lastReason.isNotBlank()) {
                Text(req.lastReason, color = p.textSecondary, fontSize = 12.sp)
            }

            when (req.status) {
                "incoming_pending" -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillBtn("Accepter", Color(0xFF10B981), Modifier.weight(1f)) { onAccept(false) }
                    ActionPillBtn("Négocier", p.accentPrimary, Modifier.weight(1f), onOpenCounter)
                    ActionPillBtn("Refuser", Color(0xFFEF4444), Modifier.weight(1f), onRefuse)
                }
                "countered" -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillBtn("Accepter", Color(0xFF10B981), Modifier.weight(1f)) { onAccept(true) }
                    ActionPillBtn("Ajuster", p.accentPrimary, Modifier.weight(1f), onOpenCounter)
                    ActionPillBtn("Refuser", Color(0xFFEF4444), Modifier.weight(1f), onRefuse)
                }
                "accepted_pending_confirm" -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillBtn("Confirmer (${Lot1Catalog.formatCurrencyEuro(req.feeOffer)})", Color(0xFF10B981), Modifier.weight(1.4f), onConfirm)
                    ActionPillBtn("Annuler", Color(0xFF64748B), Modifier.weight(0.8f), onCancel)
                }
            }

            if (counterOpen) {
                LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioNumberField("Cachet (€)", counterFeeText, onCounterFeeChange, Modifier.weight(1f))
                            StudioNumberField("Revenus (%)", counterRevText, onCounterRevChange, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioNumberField("Droits (%)", counterRightsText, onCounterRightsChange, Modifier.weight(1f))
                            StudioNumberField("Couplets", counterVersesText, onCounterVersesChange, Modifier.weight(1f))
                        }
                        ActionPillBtn("Envoyer contre-proposition", p.accentPrimary, Modifier.fillMaxWidth(), onSendCounter)
                    }
                }
            }

            if (showHistory && req.history.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    req.history.forEach { item ->
                        val actorLabel = when (item.actor) {
                            "player" -> "Toi"
                            "artist" -> req.artistName
                            else -> "Système"
                        }
                        Text("$actorLabel · ${item.label}", color = p.textMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

/**
 * Dedicated "Améliorer le Studio" view (Studios / Matériel / Producteurs).
 */
@Composable
internal fun UpgradeStudioScreen(
    gameState: AllStarzGameState,
    onSelectOrBuyStudio: (String) -> Unit,
    onBuyEquipment: (String) -> Unit,
    onSelectProducer: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    var tab by remember { mutableStateOf("studios") }

    StudioSubViewScaffold(title = "Améliorer le Studio", onBack = onBack) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("studios" to "Studios", "equip" to "Matériel", "prods" to "Producteurs").forEach { (id, label) ->
                LiquidGlassSubtleCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 999.dp,
                    priority = tab == id,
                    onClick = { tab = id },
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text(label, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        when (tab) {
            "studios" -> StudioData.STUDIOS.forEach { st ->
                val owned = st.id in gameState.studio.ownedStudioIds
                val active = st.id == gameState.studio.activeStudioId
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    highlighted = active,
                    onClick = { onSelectOrBuyStudio(st.id) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.name, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(st.subtitle, color = p.textMuted, fontSize = 11.sp)
                            Text("+${st.qualityBonus} qualité · -${st.energyCost} vie/session", color = p.accentSky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            when { active -> "ACTIF"; owned -> "UTILISER"; else -> Lot1Catalog.formatCurrencyEuro(st.buyCost) },
                            color = if (active) p.accentEmerald else p.accentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            "equip" -> StudioData.EQUIPMENT_UPGRADES.forEach { eq ->
                val owned = eq.id in gameState.studio.ownedEquipmentIds
                LiquidGlassSubtleCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    priority = owned,
                    onClick = { onBuyEquipment(eq.id) },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(eq.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(eq.desc, color = p.textMuted, fontSize = 11.sp)
                        }
                        Text(
                            if (owned) "INSTALLÉ" else Lot1Catalog.formatCurrencyEuro(eq.cost),
                            color = if (owned) p.accentEmerald else p.accentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            else -> StudioData.PRODUCERS.forEach { prod ->
                val active = prod.id == gameState.studio.activeProducerId
                LiquidGlassSubtleCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    priority = active,
                    onClick = { onSelectProducer(prod.id) },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(prod.identity, color = p.textMuted, fontSize = 10.5.sp)
                            Text("Tech ${prod.technical} · Créa ${prod.creativity} · Rép ${prod.reputation}", color = p.accentSky, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            if (active) "ACTIF" else "${prod.baseFee} €",
                            color = if (active) p.accentEmerald else p.accentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SingleDetailScreen(
    song: SongRecord,
    onBack: () -> Unit,
    onOpenPromo: (String) -> Unit,
    onOpenStats: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val sales = max(song.digitalSales, song.totalStreams / 140L)
    val rev = max(song.revenueEarned, (song.totalStreams * 0.0042).roundToLong())
    StudioSubViewScaffold(title = "Single", onBack = onBack) {
        LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioCoverArtwork(
                        coverUri = song.coverUri,
                        coverColorHex = song.coverColorHex,
                        title = song.title,
                        modifier = Modifier.size(72.dp),
                        cornerRadiusDp = 18
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(song.title, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${StudioData.getGenrePill(song.genreId).label} · ${StudioData.formatDurationMMSS(song.durationSec)}", color = p.textSecondary, fontSize = 12.sp)
                        if (song.certification != "none") {
                            Text("Certif. ${song.certification.uppercase()}", color = p.accentAmber, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Streams", Lot1Catalog.formatCompactNumber(song.totalStreams), Modifier.weight(1f))
                    KpiBox("Ventes", Lot1Catalog.formatCompactNumber(sales), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Revenus", Lot1Catalog.formatCurrencyEuro(rev), Modifier.weight(1f))
                    KpiBox("Qualité", "${song.quality}/100", Modifier.weight(1f))
                }

                if (song.featuringName.isNotBlank()) SummaryChip("Featuring : ${song.featuringName}")
                if (song.themes.isNotEmpty()) SummaryChip("Thèmes : ${song.themes.joinToString(", ")}")

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillBtn("Promouvoir", p.accentPrimary, Modifier.weight(1f)) { onOpenPromo(song.id) }
                    ActionPillBtn("Voir stats", p.accentSky, Modifier.weight(1f)) { onOpenStats(song.id) }
                }
            }
        }
    }
}

@Composable
internal fun AlbumDetailScreen(
    project: ProjectRecord,
    allSongs: List<SongRecord>,
    onBack: () -> Unit,
    onOpenStats: (String) -> Unit,
    onStartDeluxe: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val tracks = allSongs.filter { it.id in project.trackIds }
    val totalStreams = max(project.totalStreams, tracks.sumOf { it.totalStreams })
    val sales = max(project.salesCount, max(tracks.sumOf { it.digitalSales }, totalStreams / 120L))
    val rev = max(project.revenueEarned, (totalStreams * 0.0042).roundToLong())
    val formatLabel = when (project.format.lowercase()) {
        "mixtape" -> "Mixtape"
        "deluxe" -> "Deluxe"
        "ep" -> "EP"
        else -> "Album"
    }

    StudioSubViewScaffold(title = formatLabel, onBack = onBack) {
        LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioCoverArtwork(
                        coverUri = project.coverUri,
                        coverColorHex = project.coverColorHex,
                        title = project.title,
                        modifier = Modifier.size(72.dp),
                        cornerRadiusDp = 18
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(project.title, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("$formatLabel · ${StudioData.getGenrePill(project.genreId).label}", color = p.textSecondary, fontSize = 12.sp)
                        if (project.concept.isNotBlank()) {
                            Text(project.concept, color = p.textMuted, fontSize = 11.5.sp, maxLines = 2)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Streams totaux", Lot1Catalog.formatCompactNumber(totalStreams), Modifier.weight(1f))
                    KpiBox("Ventes", Lot1Catalog.formatCompactNumber(sales), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Revenus", Lot1Catalog.formatCurrencyEuro(rev), Modifier.weight(1f))
                    KpiBox("Titres", "${tracks.size}", Modifier.weight(1f))
                }

                Text("TRACKLIST", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                tracks.forEachIndexed { idx, t ->
                    LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(11.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${idx + 1}", color = p.accentSky, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${Lot1Catalog.formatCompactNumber(t.totalStreams)} streams", color = p.textMuted, fontSize = 11.sp)
                            }
                            Text("${t.quality}/100", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillBtn("Statistiques", p.accentPrimary, Modifier.weight(1f)) { onOpenStats(project.id) }
                    if (project.format.lowercase() == "album" && !project.isDeluxe) {
                        ActionPillBtn("Créer Deluxe", p.accentSky, Modifier.weight(1f)) { onStartDeluxe(project.id) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SummaryChip(text: String) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)) {
        Text(text, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun KpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(modifier = modifier, cornerRadius = 18.dp, contentPadding = PaddingValues(11.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Text(value, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun ActionPillBtn(label: String, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun StudioInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(modifier = modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(p.accentPrimary),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, color = p.textMuted, fontSize = 13.sp)
                inner()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun StudioNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 9.dp)) {
            BasicTextField(
                value = value,
                onValueChange = { next -> onValueChange(next.filter { it.isDigit() }) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                cursorBrush = SolidColor(p.accentPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
