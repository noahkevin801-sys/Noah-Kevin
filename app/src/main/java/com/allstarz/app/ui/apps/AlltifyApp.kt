package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.StudioData
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzAnimatedEqualizer
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlinx.coroutines.delay

/**
 * Full Native Alltify (Spotify-like) Streaming Platform:
 * Accueil (Filters, 2x3 Shortcuts, Editorial Playlists, Artistes populaires, Mes Projets & Singles,
 * Catalogue & Part d'écoutes, Profil Artiste Vérifié) | Recherche | Bibliothèque | Espace Artiste + Player.
 */
@Composable
fun AlltifyApp(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPitchPlaylist: (String) -> Unit,
    onToggleFavoriteSong: (String) -> Unit,
    onCreatePlaylist: (name: String, description: String) -> Unit,
    onDeletePlaylist: (playlistId: String) -> Unit,
    onAddSongToPlaylist: (playlistId: String, songId: String) -> Unit,
    onToggleFollowArtist: (handle: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF10B981)
    var activeTab by remember { mutableStateOf("home") }
    var homeFilter by remember { mutableStateOf("Tout") }
    var searchQuery by remember { mutableStateOf("") }
    var currentSongIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var shuffle by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.24f) }
    var fullPlayerOpen by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedArtistName by remember { mutableStateOf<String?>(null) }

    val playableQueue = remember(gameState.songs, gameState.artist.stageName) {
        if (gameState.songs.isNotEmpty()) {
            gameState.songs.map { Triple(it.id, it.title, gameState.artist.stageName to it.durationSec) }
        } else {
            listOf(
                Triple("demo_1", "Nuit Électrique (Démo)", "Mila Vance" to 204),
                Triple("demo_2", "Horizon Nocturne", "Kylian O." to 188),
                Triple("demo_3", "Solstice", "Soraia" to 219)
            )
        }
    }
    val safeIdx = currentSongIndex.coerceIn(0, playableQueue.lastIndex)
    val currentTrack = playableQueue[safeIdx]

    LaunchedEffect(isPlaying, safeIdx) {
        while (isPlaying) {
            delay(350L)
            progress += 0.015f
            if (progress >= 1f) {
                if (repeat) progress = 0f
                else {
                    currentSongIndex = if (shuffle) (0..playableQueue.lastIndex).random()
                    else (safeIdx + 1) % playableQueue.size
                    progress = 0f
                }
            }
        }
    }

    val tabs = listOf(
        AppTabItem("home", "Accueil", "home"),
        AppTabItem("search", "Recherche", "search"),
        AppTabItem("library", "Bibli", "layers"),
        AppTabItem("artist", "Artiste", "chart")
    )

    StarzAppChrome(
        title = "Alltify",
        subtitle = "${Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners)} auditeurs mensuels",
        accentColor = accent,
        isOnline = isOnline,
        onBack = { if (fullPlayerOpen) fullPlayerOpen = false else onBack() },
        tabs = if (fullPlayerOpen) emptyList() else tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it; selectedArtistName = null }
    ) {
        if (fullPlayerOpen) {
            val isFav = currentTrack.first in gameState.favoriteSongIds
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val curSongHex = gameState.songs.firstOrNull { it.id == currentTrack.first }?.coverColorHex
                Box(
                    modifier = Modifier
                        .size(238.dp)
                        .clip(RoundedCornerShape(30.dp))
                ) {
                    StarzGeneratedArtwork(
                        seed = "alltify_${currentTrack.first}",
                        title = currentTrack.second,
                        subtitle = currentTrack.third.first,
                        kind = ArtworkKind.COVER,
                        accentHex = curSongHex ?: "#10B981",
                        widthPx = 480,
                        heightPx = 480,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isPlaying) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black.copy(alpha = 0.56f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            StarzAnimatedEqualizer(
                                isPlaying = true,
                                barColor = accent,
                                barCount = 12,
                                modifier = Modifier.size(width = 76.dp, height = 18.dp)
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(currentTrack.second, color = p.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(currentTrack.third.first, color = p.textSecondary, fontSize = 14.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(StudioData.formatDurationMMSS((currentTrack.third.second * progress).toInt()), color = p.textMuted, fontSize = 11.sp)
                    StarzIcon(
                        if (isFav) "heart_fill" else "heart",
                        if (isFav) accent else p.textSecondary,
                        size = 22.dp,
                        modifier = Modifier.clickable { onToggleFavoriteSong(currentTrack.first) }
                    )
                    Text(StudioData.formatDurationMMSS(currentTrack.third.second), color = p.textMuted, fontSize = 11.sp)
                }
                Slider(
                    value = progress,
                    onValueChange = { progress = it },
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarzIcon("shuffle", if (shuffle) accent else p.textMuted, size = 20.dp, modifier = Modifier.clickable { shuffle = !shuffle })
                    StarzIcon("skip_prev", p.textPrimary, size = 26.dp, modifier = Modifier.clickable {
                        currentSongIndex = if (safeIdx > 0) safeIdx - 1 else playableQueue.lastIndex
                        progress = 0f
                    })
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .clickable { isPlaying = !isPlaying },
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon(if (isPlaying) "pause" else "play", Color.White, size = 26.dp, strokeWidthDp = 2.4f)
                    }
                    StarzIcon("skip_next", p.textPrimary, size = 26.dp, modifier = Modifier.clickable {
                        currentSongIndex = (safeIdx + 1) % playableQueue.size
                        progress = 0f
                    })
                    StarzIcon("repeat", if (repeat) accent else p.textMuted, size = 20.dp, modifier = Modifier.clickable { repeat = !repeat })
                }
                Text("File d'attente (${playableQueue.size})", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth())
                playableQueue.forEachIndexed { i, item ->
                    LiquidGlassSubtleCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        priority = i == safeIdx,
                        onClick = { currentSongIndex = i; progress = 0f; isPlaying = true },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${i + 1}. ${item.second}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Text(StudioData.formatDurationMMSS(item.third.second), color = p.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        "home" -> {
                            // Top filter chips: Tout | Musique | Podcasts
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Tout", "Musique", "Podcasts").forEach { chip ->
                                    val sel = homeFilter == chip
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (sel) accent else p.glassSubtleBg)
                                            .border(1.dp, if (sel) accent else p.glassSubtleBorder, RoundedCornerShape(999.dp))
                                            .clickable { homeFilter = chip }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            chip,
                                            color = if (sel) Color.White else p.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            // Top Banner: New Music Friday / Player spotlight
                            LiquidGlassCard(
                                cornerRadius = 22.dp,
                                onClick = { currentSongIndex = 0; isPlaying = true },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    accent.copy(alpha = 0.28f),
                                                    Color(0xFF6366F1).copy(alpha = 0.22f)
                                                )
                                            )
                                        )
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        StarzGeneratedArtwork(
                                            seed = "nmf_${gameState.artist.stageName}",
                                            title = "New Music Friday",
                                            subtitle = gameState.artist.stageName,
                                            kind = ArtworkKind.COVER,
                                            accentHex = "#10B981",
                                            widthPx = 180,
                                            heightPx = 180,
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("NEW MUSIC FRIDAY · ÉDITION LIVE", color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("${gameState.artist.stageName} à la une", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                            Text("${Lot1Catalog.formatCompactNumber(gameState.artist.totalStreams)} streams · ${gameState.songs.size} titres", color = p.textSecondary, fontSize = 11.sp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            StarzIcon(if (isPlaying) "pause" else "play", Color.White, size = 16.dp)
                                        }
                                    }
                                }
                            }

                            if (homeFilter == "Podcasts") {
                                Text("Podcasts & Sessions Industrie", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                listOf(
                                    Triple("Backstage Industry Talk", "Label & Contrats · 34 min", "#8B5CF6"),
                                    Triple("Mixage & Sound Design 2.1", "Studio Bastille · 28 min", "#0EA5E9"),
                                    Triple("AllTicket Live Stories", "Tournées & Scénographie · 42 min", "#F59E0B")
                                ).forEachIndexed { idx, pod ->
                                    LiquidGlassSubtleCard(
                                        cornerRadius = 16.dp,
                                        onClick = { isPlaying = true },
                                        contentPadding = PaddingValues(11.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            StarzGeneratedArtwork(
                                                seed = "pod_$idx",
                                                title = pod.first,
                                                kind = ArtworkKind.THUMBNAIL,
                                                accentHex = pod.third,
                                                widthPx = 150,
                                                heightPx = 150,
                                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pod.first, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                                Text(pod.second, color = p.textMuted, fontSize = 11.sp)
                                            }
                                            StarzIcon("play", accent, size = 18.dp)
                                        }
                                    }
                                }
                            } else {
                                // 2x3 Quick Shortcuts Grid
                                val shortcutItems = listOf(
                                    Triple(gameState.artist.stageName, "#10B981", { activeTab = "artist" }),
                                    Triple("Rap Français", "#8B5CF6", { searchQuery = "Rap"; activeTab = "search" }),
                                    Triple("Afro Hits", "#F59E0B", { searchQuery = "Afro"; activeTab = "search" }),
                                    Triple("Top 50 Monde", "#0EA5E9", { activeTab = "artist" }),
                                    Triple("New Music Friday", "#EC4899", { currentSongIndex = 0; isPlaying = true }),
                                    Triple(playableQueue.first().second, "#6366F1", { currentSongIndex = 0; isPlaying = true; fullPlayerOpen = true })
                                )
                                shortcutItems.chunked(2).forEach { pair ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEachIndexed { idx, sc ->
                                            LiquidGlassSubtleCard(
                                                modifier = Modifier.weight(1f),
                                                cornerRadius = 14.dp,
                                                onClick = sc.third,
                                                contentPadding = PaddingValues(8.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    StarzGeneratedArtwork(
                                                        seed = "sc_${sc.first}_$idx",
                                                        title = sc.first,
                                                        kind = ArtworkKind.COVER,
                                                        accentHex = sc.second,
                                                        widthPx = 110,
                                                        heightPx = 110,
                                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                    Text(
                                                        sc.first,
                                                        color = p.textPrimary,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Editorial Playlists Carousel (Rap Français, Afro Hits, New Music Friday...)
                                Text("Playlists Éditoriales", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                val edPlaylists = catalogs.appsCatalog.playlists.ifEmpty { emptyList() }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val fallbackNames = listOf("Rap Français", "Afro Hits", "New Music Friday", "Pop Urbaine", "Top 50 Monde")
                                    if (edPlaylists.isNotEmpty()) {
                                        edPlaylists.forEachIndexed { idx, pl ->
                                            val pitched = pl.id in gameState.pitchedPlaylistIds
                                            LiquidGlassCard(
                                                modifier = Modifier.width(138.dp),
                                                cornerRadius = 18.dp,
                                                highlighted = pitched,
                                                onClick = { if (!pitched) onPitchPlaylist(pl.id) else activeTab = "artist" },
                                                contentPadding = PaddingValues(10.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    StarzGeneratedArtwork(
                                                        seed = "pl_${pl.id}",
                                                        title = pl.name,
                                                        subtitle = "Éditorial",
                                                        kind = ArtworkKind.COVER,
                                                        accentHex = listOf("#10B981", "#8B5CF6", "#EC4899", "#F59E0B", "#0EA5E9")[idx % 5],
                                                        widthPx = 240,
                                                        heightPx = 240,
                                                        modifier = Modifier.fillMaxWidth().height(98.dp).clip(RoundedCornerShape(12.dp))
                                                    )
                                                    Text(pl.name, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        if (pitched) "Pitché ✓ · +${pl.boostPct}%" else "Boost +${pl.boostPct}%",
                                                        color = if (pitched) accent else p.textMuted,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        fallbackNames.forEachIndexed { idx, name ->
                                            LiquidGlassCard(
                                                modifier = Modifier.width(136.dp),
                                                cornerRadius = 18.dp,
                                                onClick = { activeTab = "artist" },
                                                contentPadding = PaddingValues(10.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    StarzGeneratedArtwork(
                                                        seed = "ed_fb_$idx",
                                                        title = name,
                                                        kind = ArtworkKind.COVER,
                                                        accentHex = listOf("#10B981", "#8B5CF6", "#EC4899", "#F59E0B", "#0EA5E9")[idx % 5],
                                                        widthPx = 240,
                                                        heightPx = 240,
                                                        modifier = Modifier.fillMaxWidth().height(98.dp).clip(RoundedCornerShape(12.dp))
                                                    )
                                                    Text(name, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Artistes populaires
                                Text("Artistes populaires", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    gameState.rivals.take(8).forEach { r ->
                                        val follow = r.handle in gameState.followedHandles
                                        LiquidGlassCard(
                                            cornerRadius = 18.dp,
                                            highlighted = selectedArtistName == r.name,
                                            onClick = { selectedArtistName = if (selectedArtistName == r.name) null else r.name },
                                            contentPadding = PaddingValues(11.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                StarzGeneratedAvatar(r.id, r.name, accentHex = "#10B981", sizeDp = 48.dp)
                                                Text(r.name, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                                Text(
                                                    "${Lot1Catalog.formatCompactNumber(r.monthlyListeners)}/m",
                                                    color = p.textMuted,
                                                    fontSize = 9.5.sp
                                                )
                                                Text(
                                                    if (follow) "Suivi ✓" else "Suivre",
                                                    color = if (follow) accent else p.accentSky,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.clickable { onToggleFollowArtist(r.handle) }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (selectedArtistName != null) {
                                    val r = gameState.rivals.firstOrNull { it.name == selectedArtistName }
                                    if (r != null) {
                                        LiquidGlassCard(cornerRadius = 18.dp, highlighted = true, contentPadding = PaddingValues(13.dp)) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("${r.name} · ${r.genreId.uppercase()}", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                                Text("${Lot1Catalog.formatCompactNumber(r.monthlyListeners)} auditeurs/mois · ${r.city}", color = p.textSecondary, fontSize = 12.sp)
                                                Text("Fans : ${Lot1Catalog.formatCompactNumber(r.fans)} · Streams : ${Lot1Catalog.formatCompactNumber(r.totalStreams)}", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                // Mes Projets & Singles
                                Text("Mes Projets & Singles", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (gameState.projects.isNotEmpty()) {
                                        gameState.projects.forEach { proj ->
                                            LiquidGlassCard(
                                                modifier = Modifier.width(136.dp),
                                                cornerRadius = 18.dp,
                                                onClick = { activeTab = "artist" },
                                                contentPadding = PaddingValues(10.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Box(modifier = Modifier.fillMaxWidth().height(98.dp).clip(RoundedCornerShape(12.dp))) {
                                                        StarzGeneratedArtwork(
                                                            seed = "proj_${proj.id}",
                                                            title = proj.title,
                                                            kind = ArtworkKind.COVER,
                                                            accentHex = proj.coverColorHex,
                                                            widthPx = 220,
                                                            heightPx = 220,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopStart)
                                                                .padding(6.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.Black.copy(alpha = 0.65f))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                proj.format.uppercase(),
                                                                color = accent,
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        }
                                                    }
                                                    Text(proj.title, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${Lot1Catalog.formatCompactNumber(proj.totalStreams)} écoutes", color = p.textMuted, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    } else {
                                        playableQueue.take(5).forEachIndexed { i, tr ->
                                            val song = gameState.songs.firstOrNull { it.id == tr.first }
                                            LiquidGlassCard(
                                                modifier = Modifier.width(136.dp),
                                                cornerRadius = 18.dp,
                                                onClick = { currentSongIndex = i; progress = 0f; isPlaying = true },
                                                contentPadding = PaddingValues(10.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Box(modifier = Modifier.fillMaxWidth().height(98.dp).clip(RoundedCornerShape(12.dp))) {
                                                        StarzGeneratedArtwork(
                                                            seed = "single_${tr.first}",
                                                            title = tr.second,
                                                            kind = ArtworkKind.COVER,
                                                            accentHex = song?.coverColorHex ?: "#10B981",
                                                            widthPx = 220,
                                                            heightPx = 220,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopStart)
                                                                .padding(6.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.Black.copy(alpha = 0.65f))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                if (song?.projectId != null) "ALBUM" else "SINGLE",
                                                                color = accent,
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        }
                                                    }
                                                    Text(tr.second, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(tr.third.first, color = p.textMuted, fontSize = 10.sp, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Catalogue & Part d'écoutes
                                Text("Catalogue & Part d'écoutes", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                val totalCatalogStreams = gameState.songs.sumOf { it.totalStreams }.coerceAtLeast(1L)
                                playableQueue.take(8).forEachIndexed { i, tr ->
                                    val fav = tr.first in gameState.favoriteSongIds
                                    val song = gameState.songs.firstOrNull { it.id == tr.first }
                                    val streams = song?.totalStreams ?: (2400L * (6 - i).coerceAtLeast(1))
                                    val revenueEur = (streams / 250L).coerceAtLeast(if (streams > 0) 4L else 0L)
                                    val shareRatio = (streams.toFloat() / totalCatalogStreams.toFloat()).coerceIn(0.08f, 1f)
                                    LiquidGlassSubtleCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 16.dp,
                                        priority = i == safeIdx && isPlaying,
                                        onClick = { currentSongIndex = i; progress = 0f; isPlaying = true },
                                        contentPadding = PaddingValues(11.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(12.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    StarzGeneratedArtwork(
                                                        seed = "alltify_${tr.first}",
                                                        title = tr.second,
                                                        kind = ArtworkKind.COVER,
                                                        accentHex = song?.coverColorHex ?: "#10B981",
                                                        widthPx = 140,
                                                        heightPx = 140,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(Color.Black.copy(alpha = if (i == safeIdx && isPlaying) 0.48f else 0.26f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        StarzIcon(if (i == safeIdx && isPlaying) "pause" else "play", Color.White, size = 15.dp)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tr.second, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        "${Lot1Catalog.formatCompactNumber(streams)} streams · +${Lot1Catalog.formatCurrencyEuro(revenueEur)}",
                                                        color = p.textMuted,
                                                        fontSize = 10.5.sp
                                                    )
                                                }
                                                StarzIcon(
                                                    if (fav) "heart_fill" else "heart",
                                                    if (fav) accent else p.textMuted,
                                                    size = 18.dp,
                                                    modifier = Modifier.clickable { onToggleFavoriteSong(tr.first) }
                                                )
                                            }
                                            // Stream share bar
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(p.glassBorder.copy(alpha = 0.35f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(shareRatio)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(accent)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Profil Artiste Vérifié card
                                LiquidGlassCard(cornerRadius = 22.dp, highlighted = true, contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        StarzGeneratedAvatar(
                                            seed = gameState.playerId,
                                            name = gameState.artist.stageName,
                                            accentHex = "#10B981",
                                            sizeDp = 50.dp
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("PROFIL ARTISTE VÉRIFIÉ ✓", color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(gameState.artist.stageName, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(
                                                "${Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners)} auditeurs mensuels",
                                                color = p.textSecondary,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(accent)
                                                .clickable { activeTab = "artist" }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text("Ma page", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }

                        "search" -> {
                            AppSearchField(searchQuery, { searchQuery = it }, "Artistes, titres, playlists…")
                            val hits = playableQueue.filter {
                                searchQuery.isBlank() || it.second.contains(searchQuery, true) || it.third.first.contains(searchQuery, true)
                            }
                            hits.forEachIndexed { i, tr ->
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 14.dp,
                                    onClick = { currentSongIndex = i; isPlaying = true; fullPlayerOpen = true },
                                    contentPadding = PaddingValues(11.dp)
                                ) {
                                    Text("${tr.second} — ${tr.third.first}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("Playlists éditoriales", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            catalogs.appsCatalog.playlists.filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) }.forEach { pl ->
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(pl.name, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Text("+${pl.boostPct}%", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        "library" -> {
                            Text("Créer une playlist", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = newPlaylistName,
                                        onValueChange = { newPlaylistName = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                        cursorBrush = SolidColor(accent),
                                        decorationBox = { inner ->
                                            if (newPlaylistName.isEmpty()) Text("Nom de playlist…", color = p.textMuted, fontSize = 12.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accent)
                                        .clickable {
                                            if (newPlaylistName.isNotBlank()) {
                                                onCreatePlaylist(newPlaylistName.trim(), "Playlist créée dans Alltify")
                                                newPlaylistName = ""
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Text("Créer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text("Favoris (${gameState.favoriteSongIds.size})", color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            gameState.userPlaylists.forEach { pl ->
                                LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                                Text("${pl.songIds.size} titre(s) · ${pl.description}", color = p.textMuted, fontSize = 11.sp)
                                            }
                                            StarzIcon("trash", p.accentRose, size = 16.dp, modifier = Modifier.clickable { onDeletePlaylist(pl.id) })
                                        }
                                        val firstAvailable = gameState.songs.firstOrNull { it.id !in pl.songIds }
                                        if (firstAvailable != null) {
                                            Text(
                                                "+ Ajouter \"${firstAvailable.title}\"",
                                                color = accent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { onAddSongToPlaylist(pl.id, firstAvailable.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // Espace Artiste analytics + Playlist pitching
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Auditeurs/mois", Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners), accent, Modifier.weight(1f))
                                MetricPill("Streams", Lot1Catalog.formatCompactNumber(gameState.artist.totalStreams), p.accentSky, Modifier.weight(1f))
                            }
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Évolution des écoutes", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                    val chartVals = gameState.songs.take(6).map { it.weeklyStreams.toFloat().coerceAtLeast(10f) }.ifEmpty { listOf(12f, 28f, 44f, 36f) }
                                    val chartLabels = gameState.songs.take(6).map { it.title.take(5) }.ifEmpty { listOf("S1", "S2", "S3", "S4") }
                                    StarzBarChart(chartVals, chartLabels, accent)
                                }
                            }
                            Text("Pitch Playlists Éditoriales", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            catalogs.appsCatalog.playlists.forEach { pl ->
                                val pitched = pl.id in gameState.pitchedPlaylistIds
                                LiquidGlassSubtleCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 16.dp,
                                    priority = pitched,
                                    onClick = { if (!pitched) onPitchPlaylist(pl.id) },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("Qualité min ${pl.minQuality} · Boost +${pl.boostPct}%", color = p.textMuted, fontSize = 10.5.sp)
                                        }
                                        Text(if (pitched) "PITCHÉ" else "PITCHER", color = if (pitched) accent else p.accentSky, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Persistent Mini-Player inside Alltify
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    cornerRadius = 16.dp,
                    onClick = { fullPlayerOpen = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val miniHex = gameState.songs.firstOrNull { it.id == currentTrack.first }?.coverColorHex
                        StarzGeneratedArtwork(
                            seed = "alltify_${currentTrack.first}",
                            title = currentTrack.second,
                            kind = ArtworkKind.COVER,
                            accentHex = miniHex ?: "#10B981",
                            widthPx = 120,
                            heightPx = 120,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentTrack.second, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(currentTrack.third.first, color = p.textMuted, fontSize = 10.5.sp)
                        }
                        StarzAnimatedEqualizer(
                            isPlaying = isPlaying,
                            barColor = accent,
                            barCount = 6,
                            modifier = Modifier.size(width = 28.dp, height = 16.dp)
                        )
                        StarzIcon(
                            if (isPlaying) "pause" else "play",
                            accent,
                            size = 20.dp,
                            modifier = Modifier.clickable { isPlaying = !isPlaying }
                        )
                    }
                }
            }
        }
    }
}
