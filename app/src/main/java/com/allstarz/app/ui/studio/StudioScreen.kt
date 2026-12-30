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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioData
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ProjectRecord
import com.allstarz.app.core.model.SongRecord
import com.allstarz.app.ui.lot1.Lot1Catalog

private enum class StudioSubView {
    DASHBOARD,
    CREATE_SINGLE,
    CREATE_ALBUM,
    STATS,
    STUDIOS_PRODUCERS,
    RELEASES_PROMO
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF7C3AED)): Color {
    return runCatching {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

/**
 * LOT 3 — Complete Studio Musical 2.1.3 Screen (Jetpack Compose).
 * Faithfully matches the 3 reference screenshots:
 * - Segmented pill `Singles | Albums`, circular Stats button, circular `+` button
 * - 3 circular tool buttons (`edit` = Écriture/Mix, `mic` = Studios/Producteurs, `megaphone` = Sorties & Promo)
 * - ZERO "Outils avancés (Studio Pro)" button (per corrective spec 2.1.3)
 * - Auto-hides the global floating dock whenever a wizard or sub-dashboard is open
 * - Adapts seamlessly to all 8 All Starz themes + Light/Dark / Dark Premium
 */
@Composable
fun StudioScreen(
    gameState: AllStarzGameState,
    onImmersiveChange: (Boolean) -> Unit,
    onCreateSingle: (
        title: String,
        genreId: String,
        subGenres: List<String>,
        themes: List<String>,
        durationSec: Int,
        explicit: Boolean,
        isCollab: Boolean,
        featuringName: String,
        coverColorHex: String,
        releaseNow: Boolean
    ) -> Unit,
    onCreateAlbum: (title: String, trackIds: List<String>, coverColorHex: String, releaseNow: Boolean) -> Unit,
    onReleaseSingle: (String) -> Unit,
    onUpgradeMixMaster: (String, String) -> Unit,
    onShootVideo: (String) -> Unit,
    onLaunchPromo: (String, String) -> Unit,
    onSelectOrBuyStudio: (String) -> Unit,
    onBuyEquipment: (String) -> Unit,
    onSelectProducer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var mainTab by remember { mutableStateOf("singles") } // "singles" | "albums"
    var subView by remember { mutableStateOf(StudioSubView.DASHBOARD) }
    var selectedSongId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(subView) {
        onImmersiveChange(subView != StudioSubView.DASHBOARD)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgPage.copy(alpha = 0.2f))
    ) {
        when (subView) {
            StudioSubView.DASHBOARD -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp)
                        .padding(top = 12.dp, bottom = 104.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 440.dp)
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top bar matching Screenshot 1: [Singles | Albums]  [Chart]  [+]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp),
                                cornerRadius = 999.dp,
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    listOf("singles" to "Singles", "albums" to "Albums").forEach { (id, label) ->
                                        val active = mainTab == id
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (active) p.dockActiveBg else Color.Transparent)
                                                .border(
                                                    width = if (active) 1.dp else 0.dp,
                                                    color = if (active) p.dockActiveBorder else Color.Transparent,
                                                    shape = RoundedCornerShape(999.dp)
                                                )
                                                .clickable { mainTab = id },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (active) p.textPrimary else p.textSecondary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }

                            // Circular Stats Button
                            LiquidGlassCard(
                                modifier = Modifier.size(54.dp),
                                cornerRadius = 999.dp,
                                onClick = { subView = StudioSubView.STATS },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    StarzIcon("chart", p.accentSky, size = 22.dp, strokeWidthDp = 2.1f)
                                }
                            }

                            // Circular + Button
                            LiquidGlassCard(
                                modifier = Modifier.size(54.dp),
                                cornerRadius = 999.dp,
                                highlighted = true,
                                onClick = {
                                    subView = if (mainTab == "singles") StudioSubView.CREATE_SINGLE else StudioSubView.CREATE_ALBUM
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    StarzIcon("plus", p.textPrimary, size = 24.dp, strokeWidthDp = 2.5f)
                                }
                            }
                        }

                        // Tool row: 3 circular buttons matching Screenshot 1 (Pencil, Mic, Megaphone)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioCircleToolButton("edit", "Mix & Écriture") {
                                selectedSongId = gameState.songs.firstOrNull()?.id
                                subView = StudioSubView.CREATE_SINGLE
                            }
                            StudioCircleToolButton("mic", "Studios & Producteurs") {
                                subView = StudioSubView.STUDIOS_PRODUCERS
                            }
                            StudioCircleToolButton("megaphone", "Sorties & Promo") {
                                subView = StudioSubView.RELEASES_PROMO
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            val activeStudio = StudioData.getStudio(gameState.studio.activeStudioId)
                            Text(
                                text = activeStudio.name,
                                color = p.textMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Main list or empty state
                        val scrollState = rememberScrollState()
                        if (mainTab == "singles") {
                            if (gameState.songs.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Aucun single disponible",
                                            color = p.textSecondary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Appuie sur + pour enregistrer ton premier morceau.",
                                            color = p.textMuted,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(scrollState),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    gameState.songs.forEach { song ->
                                        SingleCatalogCard(
                                            song = song,
                                            expanded = selectedSongId == song.id,
                                            onToggle = { selectedSongId = if (selectedSongId == song.id) null else song.id },
                                            onRelease = { onReleaseSingle(song.id) },
                                            onUpgradeMix = { tier -> onUpgradeMixMaster(song.id, tier) },
                                            onShootVideo = { onShootVideo(song.id) },
                                            onPromo = { promoId -> onLaunchPromo(song.id, promoId) }
                                        )
                                    }
                                }
                            }
                        } else {
                            if (gameState.projects.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Aucun album disponible",
                                            color = p.textSecondary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Regroupe tes singles dans un EP, une mixtape ou un album avec +.",
                                            color = p.textMuted,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(scrollState),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    gameState.projects.forEach { project ->
                                        AlbumCatalogCard(project = project, allSongs = gameState.songs)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StudioSubView.CREATE_SINGLE -> CreateSingleWizard(
                gameState = gameState,
                onBack = { subView = StudioSubView.DASHBOARD },
                onComplete = { title, genreId, subGenres, themes, dur, exp, collab, feat, colorHex, relNow ->
                    onCreateSingle(title, genreId, subGenres, themes, dur, exp, collab, feat, colorHex, relNow)
                    subView = StudioSubView.DASHBOARD
                }
            )

            StudioSubView.CREATE_ALBUM -> CreateAlbumWizard(
                gameState = gameState,
                onBack = { subView = StudioSubView.DASHBOARD },
                onComplete = { title, trackIds, colorHex, relNow ->
                    onCreateAlbum(title, trackIds, colorHex, relNow)
                    mainTab = "albums"
                    subView = StudioSubView.DASHBOARD
                }
            )

            StudioSubView.STATS -> StudioStatsDashboard(
                gameState = gameState,
                onBack = { subView = StudioSubView.DASHBOARD }
            )

            StudioSubView.STUDIOS_PRODUCERS -> StudiosAndProducersDashboard(
                gameState = gameState,
                onSelectOrBuyStudio = onSelectOrBuyStudio,
                onBuyEquipment = onBuyEquipment,
                onSelectProducer = onSelectProducer,
                onBack = { subView = StudioSubView.DASHBOARD }
            )

            StudioSubView.RELEASES_PROMO -> ReleasesAndPromoDashboard(
                gameState = gameState,
                onReleaseSingle = onReleaseSingle,
                onShootVideo = onShootVideo,
                onLaunchPromo = onLaunchPromo,
                onBack = { subView = StudioSubView.DASHBOARD }
            )
        }
    }
}

@Composable
private fun StudioCircleToolButton(
    iconName: String,
    contentDescription: String,
    onClick: () -> Unit
) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(
        modifier = Modifier.size(48.dp),
        cornerRadius = 999.dp,
        onClick = onClick,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            StarzIcon(iconName, p.textPrimary, size = 19.dp, strokeWidthDp = 2f)
        }
    }
}

@Composable
private fun SingleCatalogCard(
    song: SongRecord,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRelease: () -> Unit,
    onUpgradeMix: (String) -> Unit,
    onShootVideo: () -> Unit,
    onPromo: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val coverColor = parseHexColor(song.coverColorHex, p.accentPrimary)
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        highlighted = expanded,
        onClick = onToggle,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(coverColor)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = song.title.take(2).uppercase(),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = song.title + if (song.explicit) " (E)" else "",
                        color = p.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${StudioData.getGenrePill(song.genreId).label} · ${StudioData.formatDurationMMSS(song.durationSec)} · ${if (song.released) "Publié" else "Non-publié"}",
                        color = p.textMuted,
                        fontSize = 11.sp
                    )
                    if (song.released) {
                        Text(
                            text = "${Lot1Catalog.formatCompactNumber(song.totalStreams)} streams · Certif: ${song.certification.uppercase()}",
                            color = p.accentSky,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.accentPrimary.copy(alpha = 0.2f))
                        .border(1.dp, p.accentPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${song.quality}",
                        color = p.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!song.released) {
                        ActionChip("Publier", p.accentEmerald, onRelease)
                    }
                    if (song.mixTier != "premium") {
                        ActionChip("Mix Pro (760 €)", p.accentPrimary) { onUpgradeMix("professionnel") }
                    }
                    if (!song.hasClip) {
                        ActionChip("Clip (1 400 €)", p.accentSky, onShootVideo)
                    }
                    if ("social" !in song.promoMethods) {
                        ActionChip("Promo Réseaux (350 €)", p.accentRose) { onPromo("social") }
                    }
                    if ("radio" !in song.promoMethods) {
                        ActionChip("Promo Radio (1 100 €)", p.accentAmber) { onPromo("radio") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumCatalogCard(project: ProjectRecord, allSongs: List<SongRecord>) {
    val p = LocalStarzPalette.current
    val coverColor = parseHexColor(project.coverColorHex, p.accentPrimary)
    val trackNames = allSongs.filter { it.id in project.trackIds }.map { it.title }
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(coverColor)
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = project.format.take(3).uppercase(),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(project.title, color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "${project.format.uppercase()} · ${project.trackIds.size} titre(s) · ${Lot1Catalog.formatCompactNumber(project.totalStreams)} streams",
                    color = p.accentSky,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (trackNames.isNotEmpty()) {
                    Text(
                        text = trackNames.joinToString(" · "),
                        color = p.textMuted,
                        fontSize = 10.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.22f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text = label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * 4-Step Single Creation Wizard faithfully matching Screenshot 2 (`1 2 3 4` pill + `Résumé`, `88/100`, `Terminé`).
 */
@Composable
private fun CreateSingleWizard(
    gameState: AllStarzGameState,
    onBack: () -> Unit,
    onComplete: (
        title: String, genreId: String, subGenres: List<String>, themes: List<String>,
        durationSec: Int, explicit: Boolean, isCollab: Boolean, featuringName: String,
        coverColorHex: String, releaseNow: Boolean
    ) -> Unit
) {
    val p = LocalStarzPalette.current
    var step by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf("") }
    var selectedGenreId by remember { mutableStateOf(StudioData.getGenrePill(gameState.artist.genreId).id) }
    var selectedSubGenres by remember { mutableStateOf(setOf(StudioData.getGenrePill(gameState.artist.genreId).subGenres.first())) }
    var selectedThemes by remember { mutableStateOf(setOf("Amour", "Succès")) }
    var durationSec by remember { mutableIntStateOf(195) }
    var explicit by remember { mutableStateOf(false) }
    var isCollab by remember { mutableStateOf(false) }
    var featuringName by remember { mutableStateOf("") }
    var coverHex by remember { mutableStateOf(StudioData.COVER_PALETTES.first()) }
    var releaseNow by remember { mutableStateOf(true) }

    val genrePill = StudioData.getGenrePill(selectedGenreId)
    val predictedQuality = StudioData.computeQualityPreview(
        vocals = gameState.artist.skills.vocals,
        writing = gameState.artist.skills.writing,
        production = gameState.artist.skills.production,
        inspiration = gameState.artist.inspiration,
        genreId = genrePill.genreId,
        producerId = gameState.studio.activeProducerId,
        studioId = gameState.studio.activeStudioId,
        ownedEquipmentIds = gameState.studio.ownedEquipmentIds,
        isCollab = isCollab
    )
    val stepTitles = listOf("Genre & Style", "Détails", "Production", "Résumé")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: [1 2 3 4] step pill + Step title + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassCard(
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..4).forEach { idx ->
                            val active = step == idx
                            Box(
                                modifier = Modifier
                                    .size(width = 40.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) p.dockActiveBg else Color.Transparent)
                                    .clickable { step = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$idx",
                                    color = if (active) p.textPrimary else p.textMuted,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stepTitles[step - 1],
                    color = p.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                LiquidGlassCard(
                    modifier = Modifier.size(38.dp),
                    cornerRadius = 999.dp,
                    onClick = onBack,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        StarzIcon("close", p.textPrimary, size = 16.dp, strokeWidthDp = 2.4f)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    1 -> {
                        Text("Choisis le genre principal", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        StudioData.GENRE_PILLS.chunked(3).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { g ->
                                    val selected = selectedGenreId == g.id
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 18.dp,
                                        priority = selected,
                                        onClick = {
                                            selectedGenreId = g.id
                                            selectedSubGenres = setOf(g.subGenres.first())
                                        },
                                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
                                    ) {
                                        Text(
                                            text = g.label,
                                            color = if (selected) p.textPrimary else p.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Sous-genres (max 3)", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            genrePill.subGenres.forEach { sub ->
                                val selected = sub in selectedSubGenres
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    priority = selected,
                                    onClick = {
                                        selectedSubGenres = if (selected && selectedSubGenres.size > 1) {
                                            selectedSubGenres - sub
                                        } else if (selectedSubGenres.size < 3) {
                                            selectedSubGenres + sub
                                        } else selectedSubGenres
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text(sub, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    2 -> {
                        Text("Thèmes du morceau (max 3)", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        StudioData.THEMES.chunked(3).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { th ->
                                    val selected = th in selectedThemes
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 16.dp,
                                        priority = selected,
                                        onClick = {
                                            selectedThemes = if (selected) selectedThemes - th
                                            else if (selectedThemes.size < 3) selectedThemes + th
                                            else selectedThemes
                                        },
                                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
                                    ) {
                                        Text(
                                            th,
                                            color = p.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        val durMin = (durationSec / 60).coerceIn(1, 10)
                        val durSecPart = (durationSec % 60).coerceIn(0, 59)
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Durée exacte (1:00 – 10:59)", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        StudioData.formatDurationMMSS(durationSec),
                                        color = p.accentSky,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text("Minutes : $durMin min", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                androidx.compose.material3.Slider(
                                    value = durMin.toFloat(),
                                    onValueChange = { m ->
                                        val nm = m.toInt().coerceIn(1, 10)
                                        durationSec = nm * 60 + durSecPart
                                    },
                                    valueRange = 1f..10f,
                                    steps = 8,
                                    colors = androidx.compose.material3.SliderDefaults.colors(
                                        thumbColor = p.accentPrimary,
                                        activeTrackColor = p.accentPrimary
                                    )
                                )
                                Text("Secondes : ${durSecPart.toString().padStart(2, '0')} s", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                androidx.compose.material3.Slider(
                                    value = durSecPart.toFloat(),
                                    onValueChange = { s ->
                                        val ns = s.toInt().coerceIn(0, 59)
                                        durationSec = durMin * 60 + ns
                                    },
                                    valueRange = 0f..59f,
                                    colors = androidx.compose.material3.SliderDefaults.colors(
                                        thumbColor = p.accentSky,
                                        activeTrackColor = p.accentSky
                                    )
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    StudioData.DURATION_PRESETS_SEC.forEach { preset ->
                                        LiquidGlassSubtleCard(
                                            cornerRadius = 999.dp,
                                            priority = durationSec == preset,
                                            onClick = { durationSec = preset },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(StudioData.formatDurationMMSS(preset), color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                priority = explicit,
                                onClick = { explicit = !explicit },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Text(
                                    if (explicit) "Explicite : Oui" else "Explicite : Non",
                                    color = p.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                priority = isCollab,
                                onClick = { isCollab = !isCollab },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Text(
                                    if (isCollab) "Collaboration : Oui" else "Solo",
                                    color = p.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (isCollab) {
                            LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                                BasicTextField(
                                    value = featuringName,
                                    onValueChange = { featuringName = it },
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(p.accentPrimary),
                                    decorationBox = { inner ->
                                        if (featuringName.isEmpty()) Text("Nom de l’artiste invité (feat.)", color = p.textMuted, fontSize = 13.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Text("Couleur de pochette", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioData.COVER_PALETTES.forEach { hex ->
                                val selected = coverHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex))
                                        .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                                        .clickable { coverHex = hex }
                                )
                            }
                        }

                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            priority = releaseNow,
                            onClick = { releaseNow = !releaseNow },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Publier dès la fin de session", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(if (releaseNow) "OUI" else "COFFRE", color = p.accentSky, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    4 -> {
                        // Exact layout matching Screenshot 2 (Résumé)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp),
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                    BasicTextField(
                                        value = title,
                                        onValueChange = { title = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
                                        cursorBrush = SolidColor(p.accentPrimary),
                                        decorationBox = { inner ->
                                            if (title.isEmpty()) Text("Titre", color = p.textMuted, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(parseHexColor(coverHex))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                                    .clickable {
                                        val nextIdx = (StudioData.COVER_PALETTES.indexOf(coverHex) + 1) % StudioData.COVER_PALETTES.size
                                        coverHex = StudioData.COVER_PALETTES[nextIdx]
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Pochette", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SummaryPill("Genre: ${genrePill.label}")
                            SummaryPill("Durée: ${StudioData.formatDurationMMSS(durationSec)}")
                        }
                        SummaryPill("Sous-genre: ${selectedSubGenres.joinToString(", ").lowercase()}")
                        SummaryPill("Thème: ${selectedThemes.joinToString(", ").ifBlank { "Libre" }}")
                        SummaryPill("${if (explicit) "Explicite" else "Clean"}, ${if (isCollab) "collab" else "solo"}")

                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Qualité du single", color = p.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 28.dp, vertical = 20.dp)
                        ) {
                            Text(
                                text = "$predictedQuality/100",
                                color = p.textPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Bottom action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 1) {
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        onClick = { step -= 1 },
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text("Retour", color = p.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.accentPrimary)
                        .clickable {
                            if (step < 4) {
                                step += 1
                            } else {
                                onComplete(
                                    title,
                                    genrePill.genreId,
                                    selectedSubGenres.toList(),
                                    selectedThemes.toList(),
                                    durationSec,
                                    explicit,
                                    isCollab,
                                    featuringName,
                                    coverHex,
                                    releaseNow
                                )
                            }
                        }
                        .padding(horizontal = 28.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = if (step < 4) "Suivant" else "Terminé",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(text: String) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/**
 * 3-Step Album Creation Wizard faithfully matching Screenshot 3 (`Importer` + `Nom d'album`, `1 2 3`, tracklist pills w/ checkmarks, green `Terminé`).
 */
@Composable
private fun CreateAlbumWizard(
    gameState: AllStarzGameState,
    onBack: () -> Unit,
    onComplete: (title: String, trackIds: List<String>, coverColorHex: String, releaseNow: Boolean) -> Unit
) {
    val p = LocalStarzPalette.current
    var step by remember { mutableIntStateOf(2) } // Open directly on Tracklist like Screenshot 3
    var albumName by remember { mutableStateOf("") }
    var coverHex by remember { mutableStateOf(StudioData.COVER_PALETTES[6]) }
    var filterMode by remember { mutableStateOf("all") } // "all" | "unreleased"
    var selectedIds by remember { mutableStateOf(gameState.songs.take(1).map { it.id }.toSet()) }
    var releaseNow by remember { mutableStateOf(true) }

    val availableSongs = gameState.songs.filter {
        if (filterMode == "unreleased") !it.released else true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cover + Album Name Card matching Screenshot 3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(parseHexColor(coverHex).copy(alpha = 0.55f))
                    .border(1.dp, p.glassBorder, RoundedCornerShape(30.dp))
                    .clickable {
                        val nextIdx = (StudioData.COVER_PALETTES.indexOf(coverHex) + 1) % StudioData.COVER_PALETTES.size
                        coverHex = StudioData.COVER_PALETTES[nextIdx]
                    }
                    .padding(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("close", Color.White, size = 15.dp, strokeWidthDp = 2.4f)
                }

                Text(
                    text = "Importer",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.Center)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.78f))
                        .padding(horizontal = 20.dp, vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = albumName,
                        onValueChange = { albumName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(Color(0xFF0F172A)),
                        decorationBox = { inner ->
                            if (albumName.isEmpty()) {
                                Text("Nom d'album", color = Color(0xFF475569), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Centered 1 2 3 pill
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LiquidGlassCard(cornerRadius = 999.dp, contentPadding = PaddingValues(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..3).forEach { idx ->
                            val active = step == idx
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) p.dockActiveBg else Color.Transparent)
                                    .clickable { step = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$idx", color = if (active) p.textPrimary else p.textMuted, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Sélection de Tracklist", color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Bibliothèque des singles disponibles",
                        color = p.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.accentPrimary)
                            .clickable { filterMode = if (filterMode == "all") "unreleased" else "all" }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (filterMode == "unreleased") "Non-publié" else "Tous",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (availableSongs.isEmpty()) {
                    Text(
                        "Aucun single disponible. Crée d'abord des singles dans le Studio.",
                        color = p.textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    availableSongs.forEach { song ->
                        val picked = song.id in selectedIds
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.accentPrimary.copy(alpha = if (picked) 1f else 0.72f))
                                .clickable {
                                    selectedIds = if (picked) selectedIds - song.id else selectedIds + song.id
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(song.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                if (picked) {
                                    StarzIcon("check", Color(0xFF4ADE80), size = 18.dp, strokeWidthDp = 2.8f)
                                }
                            }
                        }
                    }
                }

                if (step == 3) {
                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        priority = releaseNow,
                        onClick = { releaseNow = !releaseNow },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Publier l'album immédiatement", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (releaseNow) "OUI" else "BROUILLON", color = p.accentEmerald, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.accentEmerald.copy(alpha = if (selectedIds.isNotEmpty()) 0.9f else 0.4f))
                        .clickable(enabled = selectedIds.isNotEmpty()) {
                            onComplete(albumName, selectedIds.toList(), coverHex, releaseNow)
                        }
                        .padding(horizontal = 28.dp, vertical = 13.dp)
                ) {
                    Text("Terminé", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun StudioStatsDashboard(gameState: AllStarzGameState, onBack: () -> Unit) {
    val p = LocalStarzPalette.current
    val totalStreams = gameState.songs.sumOf { it.totalStreams }
    val avgQuality = if (gameState.songs.isNotEmpty()) gameState.songs.map { it.quality }.average().toInt() else 0
    val releasedCount = gameState.songs.count { it.released }
    val certCount = gameState.songs.count { it.certification != "none" }

    SubDashboardScaffold(title = "Statistiques Studio", onBack = onBack) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Streams totaux", Lot1Catalog.formatCompactNumber(totalStreams), Modifier.weight(1f))
            StatTile("Qualité moy.", "$avgQuality/100", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Singles publiés", "$releasedCount", Modifier.weight(1f))
            StatTile("Certifications", "$certCount", Modifier.weight(1f))
        }

        Text("Meilleurs titres", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        gameState.songs.sortedByDescending { it.totalStreams }.take(10).forEach { song ->
            LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Qualité ${song.quality} · ${song.certification.uppercase()}", color = p.textMuted, fontSize = 11.sp)
                    }
                    Text(Lot1Catalog.formatCompactNumber(song.totalStreams), color = p.accentSky, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun StudiosAndProducersDashboard(
    gameState: AllStarzGameState,
    onSelectOrBuyStudio: (String) -> Unit,
    onBuyEquipment: (String) -> Unit,
    onSelectProducer: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    var tab by remember { mutableStateOf("studios") }

    SubDashboardScaffold(title = "Studios & Producteurs", onBack = onBack) {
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
private fun ReleasesAndPromoDashboard(
    gameState: AllStarzGameState,
    onReleaseSingle: (String) -> Unit,
    onShootVideo: (String) -> Unit,
    onLaunchPromo: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    SubDashboardScaffold(title = "Sorties & Promo", onBack = onBack) {
        if (gameState.songs.isEmpty()) {
            Text("Enregistre un single avant de lancer une campagne promo.", color = p.textMuted, fontSize = 13.sp)
        } else {
            val targetSong = gameState.songs.first()
            Text("Titre ciblé : ${targetSong.title}", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            if (!targetSong.released) {
                ActionChip("Publier sur 5 plateformes", p.accentEmerald) { onReleaseSingle(targetSong.id) }
            }
            if (!targetSong.hasClip) {
                ActionChip("Tourner le clip vidéo (1 400 €)", p.accentSky) { onShootVideo(targetSong.id) }
            }
            StudioData.PROMO_METHODS.forEach { pm ->
                val active = pm.id in targetSong.promoMethods
                LiquidGlassSubtleCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    priority = active,
                    onClick = { onLaunchPromo(targetSong.id, pm.id) },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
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
        }
    }
}

@Composable
private fun SubDashboardScaffold(
    title: String,
    onBack: () -> Unit,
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
                .widthIn(max = 440.dp)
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
                Text(title, color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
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

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(modifier = modifier, cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = p.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}
