package com.allstarz.app.ui.studio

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.AssetOrUriImage
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioData
import com.allstarz.app.core.engine.StudioEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * 4-Step Single Creation Wizard ("Écrire un single") matching the web Studio 2.1.3 UX:
 * - Steps 1..3 share the sticky Cover Import ("Importer" Gallery/Camera) + Duration + Title + Dice 🎲 header
 * - Step 1: Genre | Sous-genre (14 main genres + sub-genres)
 * - Step 2: Single Themes + exact duration sliders/presets
 * - Step 3: COLLABORATION ET INTENTION (Diss track, Explicite, Artist search, optional lyrics)
 * - Step 4: Résumé (Title, Pochette button, summary badges, "Qualité du single (XX/100)", destination & Terminé)
 */
@Composable
internal fun CreateSingleWizard(
    gameState: AllStarzGameState,
    onBack: () -> Unit,
    onComplete: (
        title: String,
        genreId: String,
        subGenres: List<String>,
        themes: List<String>,
        durationSec: Int,
        explicit: Boolean,
        isCollab: Boolean,
        featuringName: String,
        coverColorHex: String,
        releaseNow: Boolean,
        coverUri: String,
        isDissTrack: Boolean,
        lyrics: String,
        saveAsWritten: Boolean
    ) -> Unit
) {
    val p = LocalStarzPalette.current
    var step by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf("") }
    var genreMode by remember { mutableStateOf("genre") } // "genre" | "subgenre"
    var selectedGenreId by remember { mutableStateOf(StudioData.getGenrePill(gameState.artist.genreId).id) }
    var selectedSubGenres by remember { mutableStateOf(setOf(StudioData.getGenrePill(gameState.artist.genreId).subGenres.first())) }
    var customSubGenre by remember { mutableStateOf("") }
    var selectedThemes by remember { mutableStateOf(setOf("Amour", "Succès")) }
    var durationSec by remember { mutableIntStateOf(215) }
    var isDissTrack by remember { mutableStateOf(false) }
    var explicit by remember { mutableStateOf(false) }
    var collabSearch by remember { mutableStateOf("") }
    var featuringName by remember { mutableStateOf("") }
    var lyricsOpen by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf("") }
    var coverHex by remember { mutableStateOf(StudioData.COVER_PALETTES.first()) }
    var coverUri by remember { mutableStateOf("") }
    var saveAsWritten by remember { mutableStateOf(true) }
    var releaseNow by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }

    val genrePill = StudioData.getGenrePill(selectedGenreId)
    val isCollab = featuringName.isNotBlank()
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

    val artistDir = remember(gameState.rivals, gameState.artistRelations) {
        StudioEngine.getCollabDirectory(gameState)
    }

    if (showCoverDialog) {
        StudioCoverSourceDialog(
            currentColorHex = coverHex,
            hasImage = coverUri.isNotBlank(),
            onSelectImageUri = { coverUri = it },
            onSelectColorHex = { coverHex = it },
            onClearImage = { coverUri = "" },
            onDismiss = { showCoverDialog = false }
        )
    }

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
            // Top Nav Bar: < Studio | Single | Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSubtleCard(
                    cornerRadius = 999.dp,
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("‹ Studio", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("Single", color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                LiquidGlassCard(
                    modifier = Modifier.size(36.dp),
                    cornerRadius = 999.dp,
                    onClick = onBack,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        StarzIcon("close", p.textPrimary, size = 15.dp, strokeWidthDp = 2.4f)
                    }
                }
            }

            if (step < 4) {
                // Sticky Cover + Duration + Title + Dice Header Card (Steps 1-3)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    parseHexColor(coverHex).copy(alpha = 0.72f),
                                    Color(0xFF0F172A).copy(alpha = 0.88f)
                                )
                            )
                        )
                        .border(1.dp, p.glassBorder, RoundedCornerShape(26.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Clickable "Importer" cover zone (Gallery / Camera / Color)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                            .clickable { showCoverDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverUri.isNotBlank()) {
                            AssetOrUriImage(
                                pathOrUri = coverUri,
                                contentDescription = "Pochette",
                                fallbackInitials = title.ifBlank { "♪" },
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Changer", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StarzIcon("camera", Color.White.copy(alpha = 0.9f), size = 18.dp)
                                Text(
                                    text = "Importer",
                                    color = Color.White.copy(alpha = 0.95f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Bottom bar: [Duration pill] [Title input + Dice 🎲]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                                .clickable {
                                    val presets = StudioData.DURATION_PRESETS_SEC
                                    val idx = presets.indexOf(durationSec)
                                    durationSec = presets[(idx + 1) % presets.size]
                                }
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = StudioData.formatDurationMMSS(durationSec),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.88f))
                                .padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BasicTextField(
                                value = title,
                                onValueChange = { title = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color(0xFF0F172A), fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold),
                                cursorBrush = SolidColor(Color(0xFF0F172A)),
                                decorationBox = { inner ->
                                    if (title.isEmpty()) Text("Titre", color = Color(0xFF64748B), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    inner()
                                },
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(p.accentPrimary.copy(alpha = 0.16f))
                                    .clickable {
                                        title = StudioData.RANDOM_SINGLE_TITLES.random()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎲", fontSize = 15.sp)
                            }
                        }
                    }
                }
            }

            // Step selector 1 | 2 | 3 | 4
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassCard(cornerRadius = 999.dp, contentPadding = PaddingValues(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..4).forEach { idx ->
                            val active = step == idx
                            Box(
                                modifier = Modifier
                                    .size(width = 42.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) p.dockActiveBg else Color.Transparent)
                                    .clickable { step = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$idx",
                                    color = if (active) p.textPrimary else p.textMuted,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                if (step == 4) {
                    Text("Résumé", color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Step Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    1 -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("genre" to "Genre", "subgenre" to "Sous-genre").forEach { (id, lbl) ->
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 999.dp,
                                    priority = genreMode == id,
                                    onClick = { genreMode = id },
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Text(lbl, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }

                        if (genreMode == "genre") {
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
                                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        } else {
                            genrePill.subGenres.chunked(2).forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { sub ->
                                        val selected = sub in selectedSubGenres
                                        LiquidGlassSubtleCard(
                                            modifier = Modifier.weight(1f),
                                            cornerRadius = 18.dp,
                                            priority = selected,
                                            onClick = {
                                                selectedSubGenres = if (selected && selectedSubGenres.size > 1) {
                                                    selectedSubGenres - sub
                                                } else if (!selected && selectedSubGenres.size < 3) {
                                                    selectedSubGenres + sub
                                                } else selectedSubGenres
                                            },
                                            contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                                        ) {
                                            Text(sub, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                    repeat(2 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }

                            StudioInputField(
                                value = customSubGenre,
                                onValueChange = {
                                    customSubGenre = it
                                    if (it.isNotBlank()) selectedSubGenres = setOf(it.trim())
                                },
                                placeholder = "Ou saisis un sous-genre personnalisé..."
                            )
                        }
                    }

                    2 -> {
                        Text("Thèmes du single", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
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
                                            text = if (selected) "$th ✓" else th,
                                            color = p.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 1
                                        )
                                    }
                                }
                                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }

                        val durMin = (durationSec / 60).coerceIn(1, 10)
                        val durSecPart = (durationSec % 60).coerceIn(0, 59)
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Durée précise (1:00 – 10:59)", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(StudioData.formatDurationMMSS(durationSec), color = p.accentSky, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text("Minutes : $durMin min", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = durMin.toFloat(),
                                    onValueChange = { m -> durationSec = m.toInt().coerceIn(1, 10) * 60 + durSecPart },
                                    valueRange = 1f..10f,
                                    steps = 8,
                                    colors = SliderDefaults.colors(thumbColor = p.accentPrimary, activeTrackColor = p.accentPrimary)
                                )
                                Text("Secondes : ${durSecPart.toString().padStart(2, '0')} s", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = durSecPart.toFloat(),
                                    onValueChange = { s -> durationSec = durMin * 60 + s.toInt().coerceIn(0, 59) },
                                    valueRange = 0f..59f,
                                    colors = SliderDefaults.colors(thumbColor = p.accentSky, activeTrackColor = p.accentSky)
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
                        Text("COLLABORATION ET INTENTION", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WizardCheckboxCard(
                                label = "Diss track",
                                checked = isDissTrack,
                                onToggle = { isDissTrack = !isDissTrack },
                                modifier = Modifier.weight(1f)
                            )
                            WizardCheckboxCard(
                                label = "Explicite",
                                checked = explicit,
                                onToggle = { explicit = !explicit },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Collaboration", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        StudioInputField(
                            value = collabSearch,
                            onValueChange = { collabSearch = it },
                            placeholder = "Recherche nom d'artiste"
                        )

                        if (featuringName.isNotBlank()) {
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = true,
                                onClick = { featuringName = "" },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Feat. $featuringName   ✕", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        val q = collabSearch.trim().lowercase()
                        val matches = artistDir.filter {
                            if (q.isEmpty()) true else it.name.lowercase().contains(q) || it.genreLabel.lowercase().contains(q)
                        }.take(5)

                        if (q.isNotEmpty() || featuringName.isBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                matches.forEach { art ->
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 16.dp,
                                        priority = featuringName == art.name,
                                        onClick = {
                                            featuringName = art.name
                                            collabSearch = ""
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(art.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("${art.genreLabel} · Pop ${art.popularity}", color = p.textMuted, fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }
                        }

                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            onClick = { lyricsOpen = !lyricsOpen },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = if (lyricsOpen) "Masquer les paroles" else "Ajouter des paroles (optionnel)",
                                color = p.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (lyricsOpen) {
                            LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
                                BasicTextField(
                                    value = lyrics,
                                    onValueChange = { lyrics = it },
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(p.accentPrimary),
                                    decorationBox = { inner ->
                                        if (lyrics.isEmpty()) Text("Écris librement tes couplets ou notes de refrain...", color = p.textMuted, fontSize = 12.5.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth().height(92.dp)
                                )
                            }
                        }
                    }

                    4 -> {
                        // Exact Résumé view matching screenshot & prompt specification
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassCard(
                                modifier = Modifier.weight(1f).height(72.dp),
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                    BasicTextField(
                                        value = title,
                                        onValueChange = { title = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold),
                                        cursorBrush = SolidColor(p.accentPrimary),
                                        decorationBox = { inner ->
                                            if (title.isEmpty()) Text("Titre", color = p.textMuted, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(parseHexColor(coverHex))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                    .clickable { showCoverDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (coverUri.isNotBlank()) {
                                    AssetOrUriImage(
                                        pathOrUri = coverUri,
                                        contentDescription = "Pochette",
                                        fallbackInitials = "♪",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text("Pochette", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryChip("Genre: ${genrePill.label}")
                            SummaryChip("Durée: ${StudioData.formatDurationMMSS(durationSec)}")
                        }
                        SummaryChip("Sous-genre: ${selectedSubGenres.joinToString(", ").ifBlank { "Aucun" }}")
                        SummaryChip("Thème: ${selectedThemes.joinToString(", ").ifBlank { "Libre" }}")

                        val intentionParts = buildList {
                            add(if (explicit) "Explicite" else "Clean")
                            if (isDissTrack) add("Diss track")
                            if (featuringName.isNotBlank()) add("feat. $featuringName") else add("solo")
                        }
                        SummaryChip("Intention: ${intentionParts.joinToString(", ")}")

                        // Highlighted "Qualité du single (XX/100)" block
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            highlighted = true,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Qualité du single", color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.accentPrimary.copy(alpha = 0.25f))
                                        .border(1.dp, p.accentPrimary, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("$predictedQuality/100", color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        // Save destination toggle: "Singles écrits" vs "Enregistrés"
                        Text("Enregistrement", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                priority = saveAsWritten,
                                onClick = {
                                    saveAsWritten = true
                                    releaseNow = false
                                },
                                contentPadding = PaddingValues(11.dp)
                            ) {
                                Text("Singles écrits", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                            LiquidGlassSubtleCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                priority = !saveAsWritten,
                                onClick = { saveAsWritten = false },
                                contentPadding = PaddingValues(11.dp)
                            ) {
                                Text("Enregistrés (Studio)", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            // Bottom Wizard Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 1) {
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        onClick = { step -= 1 },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp)
                    ) {
                        Text("Retour", color = p.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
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
                                    releaseNow,
                                    coverUri,
                                    isDissTrack,
                                    lyrics,
                                    saveAsWritten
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
private fun WizardCheckboxCard(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    LiquidGlassSubtleCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        priority = checked,
        onClick = onToggle,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (checked) p.accentPrimary else Color.Transparent)
                    .border(1.5.dp, if (checked) p.accentPrimary else p.textMuted, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    StarzIcon("check", Color.White, size = 13.dp, strokeWidthDp = 2.8f)
                }
            }
        }
    }
}

/**
 * 3-Step Project Creation Wizard (Album / Mixtape / Deluxe) with ZERO layout overlap
 * between "Importer" cover zone and "Nom d'album" field.
 */
@Composable
internal fun CreateAlbumWizard(
    gameState: AllStarzGameState,
    initialFormat: String = "album",
    initialParentAlbumId: String = "",
    onBack: () -> Unit,
    onComplete: (
        title: String,
        trackIds: List<String>,
        coverColorHex: String,
        releaseNow: Boolean,
        format: String,
        concept: String,
        coverUri: String,
        scheduledDay: Int,
        platforms: List<String>,
        promoMethod: String,
        parentAlbumId: String
    ) -> Unit
) {
    val p = LocalStarzPalette.current
    var step by remember { mutableIntStateOf(1) }
    var albumName by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(initialFormat) } // "album" | "mixtape" | "deluxe"
    var parentAlbumId by remember { mutableStateOf(initialParentAlbumId) }
    var concept by remember { mutableStateOf("") }
    var coverHex by remember { mutableStateOf(StudioData.COVER_PALETTES[6]) }
    var coverUri by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("available") } // "reserved" | "available" | "all"
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var releaseNow by remember { mutableStateOf(true) }
    var scheduledDay by remember { mutableIntStateOf(gameState.artist.dayOffset + 7) }
    var calPageOffset by remember { mutableIntStateOf(0) }
    var selectedPlatforms by remember { mutableStateOf(setOf("alltify", "allmusic", "allcloud", "allradio", "alltub")) }
    var promoMethod by remember { mutableStateOf("") }
    var showCoverDialog by remember { mutableStateOf(false) }

    val existingAlbums = gameState.projects.filter { it.format.equals("album", true) }
    val recordedSongs = gameState.songs.filter { it.status != "written" }
    val filteredSongs = when (filterMode) {
        "reserved" -> recordedSongs.filter { it.reservedForAlbum && !it.released }
        "available" -> recordedSongs.filter { !it.released }
        else -> recordedSongs
    }

    if (showCoverDialog) {
        StudioCoverSourceDialog(
            currentColorHex = coverHex,
            hasImage = coverUri.isNotBlank(),
            onSelectImageUri = { coverUri = it },
            onSelectColorHex = { coverHex = it },
            onClearImage = { coverUri = "" },
            onDismiss = { showCoverDialog = false }
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Non-overlapping Cover Card: structured Column so "Importer" NEVER overlaps "Nom d'album"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                parseHexColor(coverHex).copy(alpha = 0.72f),
                                Color(0xFF0F172A).copy(alpha = 0.88f)
                            )
                        )
                    )
                    .border(1.dp, p.glassBorder, RoundedCornerShape(26.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                        .clickable { showCoverDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (coverUri.isNotBlank()) {
                        AssetOrUriImage(
                            pathOrUri = coverUri,
                            contentDescription = "Pochette projet",
                            fallbackInitials = albumName.ifBlank { "LP" },
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StarzIcon("camera", Color.White, size = 18.dp)
                            Text("Importer", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("close", Color.White, size = 13.dp, strokeWidthDp = 2.4f)
                    }
                }

                // Separate bottom row for "Nom d'album" — zero chance of overlapping "Importer"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.88f))
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = albumName,
                        onValueChange = { albumName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color(0xFF0F172A),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(Color(0xFF0F172A)),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                if (albumName.isEmpty()) {
                                    Text("Nom d'album", color = Color(0xFF64748B), fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Centered Step Pill 1 | 2 | 3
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

            // Step Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    1 -> {
                        Text("Type de projet", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("album" to "Album", "mixtape" to "Mixtape", "deluxe" to "Deluxe").forEach { (id, lbl) ->
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 999.dp,
                                    priority = format == id,
                                    onClick = {
                                        format = id
                                        if (id != "deluxe") parentAlbumId = ""
                                    },
                                    contentPadding = PaddingValues(vertical = 11.dp)
                                ) {
                                    Text(lbl, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }

                        if (format == "deluxe") {
                            Text("Album parent", color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            if (existingAlbums.isEmpty()) {
                                Text("Crée d'abord un album pour préparer une édition Deluxe.", color = p.textMuted, fontSize = 12.sp)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    existingAlbums.forEach { alb ->
                                        LiquidGlassSubtleCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 16.dp,
                                            priority = parentAlbumId == alb.id,
                                            onClick = { parentAlbumId = alb.id },
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Text(alb.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }

                        StudioInputField(
                            value = concept,
                            onValueChange = { concept = it },
                            placeholder = "Concept ou direction artistique (optionnel)"
                        )
                    }

                    2 -> {
                        Text("Sélection de Tracklist", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("reserved" to "Gardés pour album", "available" to "Non-publié", "all" to "Tous").forEach { (id, lbl) ->
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    priority = filterMode == id,
                                    onClick = { filterMode = id },
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                ) {
                                    Text(lbl, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        if (filteredSongs.isEmpty()) {
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
                                Text(
                                    text = "Aucun morceau enregistré disponible dans ce filtre. Enregistre un single ou utilise l'option « Garder pour un album ».",
                                    color = p.textMuted,
                                    fontSize = 12.5.sp
                                )
                            }
                        } else {
                            filteredSongs.forEach { song ->
                                val picked = song.id in selectedIds
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 999.dp,
                                    priority = picked,
                                    onClick = {
                                        selectedIds = if (picked) selectedIds - song.id else selectedIds + song.id
                                    },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(song.title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(
                                                text = "${song.quality}/100" + if (song.reservedForAlbum) " · Gardé pour album" else "",
                                                color = p.textMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                        if (picked) {
                                            StarzIcon("check", Color(0xFF4ADE80), size = 18.dp, strokeWidthDp = 2.8f)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        val startDay = gameState.artist.dayOffset + (calPageOffset * 7)
                        val headerParts = getStudioDateParts(startDay)
                        Text("Date de Publication", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                onClick = { calPageOffset += 1 },
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                            ) {
                                Text("${headerParts.monthLabel} ›", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                onClick = { calPageOffset = 0 },
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                            ) {
                                Text("${headerParts.year}", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = releaseNow,
                                onClick = { releaseNow = true },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Maintenant", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (0 until 14).forEach { i ->
                                val off = startDay + i
                                val info = getStudioDateParts(off)
                                val active = !releaseNow && scheduledDay == off
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.width(74.dp),
                                    cornerRadius = 16.dp,
                                    priority = active,
                                    onClick = {
                                        releaseNow = false
                                        scheduledDay = off
                                    },
                                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(info.weekday.take(3), color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        Text("${info.dayNum}", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        Text("Plate-forme de publication", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioData.PLATFORMS.forEach { pl ->
                                val sel = pl.id in selectedPlatforms
                                LiquidGlassSubtleCard(
                                    cornerRadius = 16.dp,
                                    priority = sel,
                                    onClick = {
                                        selectedPlatforms = if (sel && selectedPlatforms.size > 1) selectedPlatforms - pl.id else selectedPlatforms + pl.id
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(pl.label, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Text("Méthodes de promotion (optionnel)", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        StudioData.PROMO_METHODS.take(4).forEach { pm ->
                            val sel = promoMethod == pm.id
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                priority = sel,
                                onClick = { promoMethod = if (sel) "" else pm.id },
                                contentPadding = PaddingValues(11.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(pm.label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(pm.desc, color = p.textMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 1) {
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        onClick = { step -= 1 },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp)
                    ) {
                        Text("Retour", color = p.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }

                if (step < 3) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.accentPrimary)
                            .clickable { step += 1 }
                            .padding(horizontal = 26.dp, vertical = 12.dp)
                    ) {
                        Text("Suivant", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    val canFinish = selectedIds.isNotEmpty() || (format == "deluxe" && parentAlbumId.isNotBlank())
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF10B981).copy(alpha = if (canFinish) 1f else 0.4f))
                            .clickable(enabled = canFinish) {
                                onComplete(
                                    albumName,
                                    selectedIds.toList(),
                                    coverHex,
                                    releaseNow,
                                    format,
                                    concept,
                                    coverUri,
                                    if (releaseNow) -1 else scheduledDay,
                                    selectedPlatforms.toList(),
                                    promoMethod,
                                    parentAlbumId
                                )
                            }
                            .padding(horizontal = 28.dp, vertical = 13.dp)
                    ) {
                        Text("Terminé", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

/**
 * Complete Studio Statistics Dashboard (📊):
 * - Tabs: "Singles" and "Albums"
 * - Selector chips + Detailed card displaying exact 4 KPIs:
 *   "Streams totaux", "Ventes", "Revenus (€)", "Catégorie"
 * - Two distinct Canvas charts:
 *   1. "Évolution des streams" (Blue curve + data points)
 *   2. "Évolution des ventes" (Green curve + data points)
 */
@Composable
internal fun StudioStatsDashboard(
    gameState: AllStarzGameState,
    initialCat: String = "singles",
    initialItemId: String = "",
    onBack: () -> Unit
) {
    val p = LocalStarzPalette.current
    var cat by remember { mutableStateOf(initialCat) } // "singles" | "albums"
    var selectedItemId by remember { mutableStateOf(initialItemId) }

    val singles = gameState.songs.filter { it.released }
    val albums = gameState.projects

    StudioSubViewScaffold(title = "Statistiques", onBack = onBack) {
        // Tabs: Singles | Albums
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            cornerRadius = 999.dp,
            contentPadding = PaddingValues(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                listOf("singles" to "Singles", "albums" to "Albums").forEach { (id, label) ->
                    val active = cat == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) p.dockActiveBg else Color.Transparent)
                            .clickable {
                                cat = id
                                selectedItemId = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (active) p.textPrimary else p.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (cat == "singles") {
            if (singles.isEmpty()) {
                LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(22.dp)) {
                    Text("Aucune donnée single disponible. Publie un single pour suivre ses courbes.", color = p.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            } else {
                val activeSong = singles.firstOrNull { it.id == selectedItemId } ?: singles.first()
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    singles.forEach { s ->
                        LiquidGlassSubtleCard(
                            cornerRadius = 999.dp,
                            priority = activeSong.id == s.id,
                            onClick = { selectedItemId = s.id },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(s.title, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                val sales = max(activeSong.digitalSales, max(1L, activeSong.totalStreams / 140L))
                val revenue = max(activeSong.revenueEarned, (activeSong.totalStreams * 0.0042).roundToLong())
                val streamSeries = if (activeSong.streamHistory.isNotEmpty()) activeSong.streamHistory else listOf(activeSong.totalStreams)
                val salesSeries = if (activeSong.salesHistory.isNotEmpty()) activeSong.salesHistory else listOf(sales)

                StatsDetailSection(
                    title = activeSong.title,
                    subtitle = "${StudioData.getGenrePill(activeSong.genreId).label} · Qualité ${activeSong.quality}/100",
                    coverUri = activeSong.coverUri,
                    coverColorHex = activeSong.coverColorHex,
                    totalStreams = activeSong.totalStreams,
                    totalSales = sales,
                    totalRevenue = revenue,
                    categoryLabel = "Single",
                    streamSeries = streamSeries,
                    salesSeries = salesSeries
                )
            }
        } else {
            if (albums.isEmpty()) {
                LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(22.dp)) {
                    Text("Aucune donnée album disponible.", color = p.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            } else {
                val activeProj = albums.firstOrNull { it.id == selectedItemId } ?: albums.first()
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    albums.forEach { alb ->
                        LiquidGlassSubtleCard(
                            cornerRadius = 999.dp,
                            priority = activeProj.id == alb.id,
                            onClick = { selectedItemId = alb.id },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(alb.title, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                val projTracks = gameState.songs.filter { it.id in activeProj.trackIds }
                val totalStreams = max(activeProj.totalStreams, projTracks.sumOf { it.totalStreams })
                val sales = max(activeProj.salesCount, max(projTracks.sumOf { it.digitalSales }, totalStreams / 120L))
                val revenue = max(activeProj.revenueEarned, (totalStreams * 0.0042).roundToLong())
                val streamSeries = if (activeProj.streamHistory.isNotEmpty()) activeProj.streamHistory else listOf(totalStreams)
                val salesSeries = if (activeProj.salesHistory.isNotEmpty()) activeProj.salesHistory else listOf(sales)
                val catLabel = when (activeProj.format.lowercase()) {
                    "mixtape" -> "Mixtape"
                    "deluxe" -> "Deluxe"
                    else -> "Album"
                }

                StatsDetailSection(
                    title = activeProj.title,
                    subtitle = "${activeProj.trackIds.size} titre(s) · ${StudioData.getGenrePill(activeProj.genreId).label}",
                    coverUri = activeProj.coverUri,
                    coverColorHex = activeProj.coverColorHex,
                    totalStreams = totalStreams,
                    totalSales = sales,
                    totalRevenue = revenue,
                    categoryLabel = catLabel,
                    streamSeries = streamSeries,
                    salesSeries = salesSeries
                )
            }
        }
    }
}

@Composable
private fun StatsDetailSection(
    title: String,
    subtitle: String,
    coverUri: String,
    coverColorHex: String,
    totalStreams: Long,
    totalSales: Long,
    totalRevenue: Long,
    categoryLabel: String,
    streamSeries: List<Long>,
    salesSeries: List<Long>
) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(15.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioCoverArtwork(
                    coverUri = coverUri,
                    coverColorHex = coverColorHex,
                    title = title,
                    modifier = Modifier.size(56.dp),
                    cornerRadiusDp = 14
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = p.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, color = p.textMuted, fontSize = 11.5.sp)
                }
            }

            // Exact 4 metrics requested: Streams totaux, Ventes, Revenus (€), Catégorie
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiBox("Streams totaux", Lot1Catalog.formatCompactNumber(totalStreams), Modifier.weight(1f))
                KpiBox("Ventes", Lot1Catalog.formatCompactNumber(totalSales), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiBox("Revenus (€)", Lot1Catalog.formatCurrencyEuro(totalRevenue), Modifier.weight(1f))
                KpiBox("Catégorie", categoryLabel, Modifier.weight(1f))
            }

            // Chart 1: Blue "Évolution des streams"
            StudioLineChartCard(
                label = "Évolution des streams",
                series = streamSeries,
                lineColor = Color(0xFF38BDF8)
            )

            // Chart 2: Green "Évolution des ventes"
            StudioLineChartCard(
                label = "Évolution des ventes",
                series = salesSeries,
                lineColor = Color(0xFF10B981)
            )
        }
    }
}

@Composable
private fun StudioLineChartCard(
    label: String,
    series: List<Long>,
    lineColor: Color
) {
    val p = LocalStarzPalette.current
    val safeSeries = series.map { max(0L, it) }
    val latest = safeSeries.lastOrNull() ?: 0L
    val maxPeak = safeSeries.maxOrNull() ?: 0L

    LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                Text(Lot1Catalog.formatCompactNumber(latest), color = lineColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }

            if (safeSeries.isEmpty()) {
                Text("Aucune donnée enregistrée.", color = p.textMuted, fontSize = 12.sp)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val padX = 14f
                    val padY = 14f
                    val maxVal = safeSeries.maxOrNull()?.toFloat() ?: 1f
                    val minVal = safeSeries.minOrNull()?.toFloat() ?: 0f
                    val span = if (maxVal == minVal) 1f else (maxVal - minVal)

                    val pts = safeSeries.mapIndexed { idx, v ->
                        val x = if (safeSeries.size == 1) w / 2f else padX + (idx.toFloat() / (safeSeries.size - 1)) * (w - padX * 2f)
                        val y = (h - padY) - ((v.toFloat() - minVal) / span) * (h - padY * 2f)
                        Offset(x, y)
                    }

                    // Horizontal subtle reference lines
                    for (g in 0..2) {
                        val gy = padY + (g / 2f) * (h - padY * 2f)
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(padX, gy),
                            end = Offset(w - padX, gy),
                            strokeWidth = 1.5f
                        )
                    }

                    if (pts.size > 1) {
                        val area = Path().apply {
                            moveTo(pts.first().x, h - padY)
                            pts.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(pts.last().x, h - padY)
                            close()
                        }
                        drawPath(area, color = lineColor.copy(alpha = 0.18f))

                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x, pts[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    pts.forEach { pt ->
                        drawCircle(color = Color.White, radius = 7.5f, center = pt)
                        drawCircle(color = lineColor, radius = 5.5f, center = pt)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (safeSeries.size > 1) "${safeSeries.size} points d'historique" else "1 point (début de sortie)",
                        color = p.textMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Max ${Lot1Catalog.formatCompactNumber(maxPeak)}",
                        color = p.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
