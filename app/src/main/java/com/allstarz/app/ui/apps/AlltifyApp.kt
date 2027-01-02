package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
 * 100% Spotify-faithful Alltify Streaming Platform:
 * - Dark #121212 surface, elevated #282828 tiles, Spotify Green #1ED760
 * - Top bar: Back + User Avatar + "Tout" / "Musique" / "Podcasts" pills
 * - 2-column compact 3x2 quick-access grid at the top (square cover left + bold title)
 * - Horizontal carousels of borderless square covers (Playlists Éditoriales, Artistes populaires, Mes Projets & Singles)
 * - Sticky Mini-Player right above bottom nav bar with 2.dp progress line along its bottom edge + Full Now Playing view
 * - Spotify Verified Artist Profile tab ("artist"): edge-to-edge banner, "Artiste vérifié", #1ED760 Play circle & Top 5 Populaires list.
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
    val bgSpotify = Color(0xFF121212)
    val surfaceTile = Color(0xFF282828)
    val chipBg = Color(0xFF2A2A2A)
    val spotGreen = Color(0xFF1ED760)
    val spotBlue = Color(0xFF3D91F4)
    val mutedText = Color(0xFFB3B3B3)

    var activeTab by remember { mutableStateOf("home") } // "home" | "search" | "library" | "artist"
    var homeFilter by remember { mutableStateOf("Tout") } // "Tout" | "Musique" | "Podcasts"
    var searchQuery by remember { mutableStateOf("") }
    var currentSongIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var shuffle by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.28f) }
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

    if (fullPlayerOpen) {
        // Authentic Full-Screen Spotify Now Playing Player
        val isFav = currentTrack.first in gameState.favoriteSongIds
        val curSongHex = gameState.songs.firstOrNull { it.id == currentTrack.first }?.coverColorHex ?: "#1ED760"
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1F2D27), bgSpotify, Color(0xFF0A0A0A))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StarzIcon(
                    "arrow_down",
                    Color.White,
                    size = 22.dp,
                    modifier = Modifier.clickable { fullPlayerOpen = false }
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LECTURE EN COURS", color = mutedText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Alltify • ${currentTrack.third.first}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                StarzIcon("more_horiz", Color.White, size = 20.dp)
            }

            StarzGeneratedArtwork(
                seed = "alltify_${currentTrack.first}",
                title = currentTrack.second,
                subtitle = currentTrack.third.first,
                kind = ArtworkKind.COVER,
                accentHex = curSongHex,
                widthPx = 560,
                heightPx = 560,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(currentTrack.second, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(currentTrack.third.first, color = mutedText, fontSize = 14.sp, maxLines = 1)
                }
                StarzIcon(
                    if (isFav) "heart_fill" else "heart",
                    if (isFav) spotGreen else Color.White,
                    size = 24.dp,
                    modifier = Modifier.clickable { onToggleFavoriteSong(currentTrack.first) }
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = progress,
                    onValueChange = { progress = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(StudioData.formatDurationMMSS((currentTrack.third.second * progress).toInt()), color = mutedText, fontSize = 11.sp)
                    Text(StudioData.formatDurationMMSS(currentTrack.third.second), color = mutedText, fontSize = 11.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarzIcon("shuffle", if (shuffle) spotGreen else mutedText, size = 21.dp, modifier = Modifier.clickable { shuffle = !shuffle })
                StarzIcon("skip_prev", Color.White, size = 28.dp, modifier = Modifier.clickable {
                    currentSongIndex = if (safeIdx > 0) safeIdx - 1 else playableQueue.lastIndex
                    progress = 0f
                })
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { isPlaying = !isPlaying },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon(if (isPlaying) "pause" else "play", Color.Black, size = 26.dp, strokeWidthDp = 2.4f)
                }
                StarzIcon("skip_next", Color.White, size = 28.dp, modifier = Modifier.clickable {
                    currentSongIndex = (safeIdx + 1) % playableQueue.size
                    progress = 0f
                })
                StarzIcon("repeat", if (repeat) spotGreen else mutedText, size = 21.dp, modifier = Modifier.clickable { repeat = !repeat })
            }

            Text("File d'attente (${playableQueue.size})", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                playableQueue.forEachIndexed { i, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (i == safeIdx) surfaceTile else Color.Transparent)
                            .clickable { currentSongIndex = i; progress = 0f; isPlaying = true }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${i + 1}. ${item.second}",
                                color = if (i == safeIdx) spotGreen else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(item.third.first, color = mutedText, fontSize = 11.sp)
                        }
                        Text(StudioData.formatDurationMMSS(item.third.second), color = mutedText, fontSize = 11.sp)
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgSpotify)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Main Scrollable Spotify Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                when (activeTab) {
                    "home" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Top Spotify Bar: Back + User Avatar + Filter Pills ("Tout", "Musique", "Podcasts")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable(onClick = onBack))
                                Box(modifier = Modifier.clickable { activeTab = "artist" }) {
                                    StarzGeneratedAvatar(
                                        seed = gameState.playerId,
                                        name = gameState.artist.stageName,
                                        accentHex = "#1ED760",
                                        sizeDp = 30.dp
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Tout", "Musique", "Podcasts").forEach { chip ->
                                        val sel = homeFilter == chip
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (sel) spotGreen else chipBg)
                                                .clickable { homeFilter = chip }
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                chip,
                                                color = if (sel) Color.Black else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            if (homeFilter == "Podcasts") {
                                Text("Podcasts & Sessions Industrie", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                listOf(
                                    Triple("Backstage Industry Talk", "Label & Contrats · 34 min", "#8B5CF6"),
                                    Triple("Mixage & Sound Design 2.1", "Studio Bastille · 28 min", "#0EA5E9"),
                                    Triple("AllTicket Live Stories", "Tournées & Scénographie · 42 min", "#F59E0B")
                                ).forEachIndexed { idx, pod ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(surfaceTile)
                                            .clickable { isPlaying = true }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        StarzGeneratedArtwork(
                                            seed = "pod_$idx",
                                            title = pod.first,
                                            kind = ArtworkKind.THUMBNAIL,
                                            accentHex = pod.third,
                                            widthPx = 150,
                                            heightPx = 150,
                                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(6.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pod.first, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                            Text(pod.second, color = mutedText, fontSize = 11.5.sp)
                                        }
                                        StarzIcon("play", spotGreen, size = 20.dp)
                                    }
                                }
                            } else {
                                // Spotify Signature 2-Column 3x2 Quick-Access Grid
                                val shortcutItems = listOf(
                                    Triple(gameState.artist.stageName, "#1ED760", { activeTab = "artist" }),
                                    Triple("Rap Français", "#8B5CF6", { searchQuery = "Rap"; activeTab = "search" }),
                                    Triple("Afro Hits", "#F59E0B", { searchQuery = "Afro"; activeTab = "search" }),
                                    Triple("Top 50 Monde", "#0EA5E9", { activeTab = "artist" }),
                                    Triple("New Music Friday", "#EC4899", { currentSongIndex = 0; isPlaying = true }),
                                    Triple(playableQueue.first().second, "#6366F1", { currentSongIndex = 0; isPlaying = true; fullPlayerOpen = true })
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    shortcutItems.chunked(2).forEach { pair ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pair.forEachIndexed { idx, sc ->
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(54.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(surfaceTile)
                                                        .clickable(onClick = sc.third),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    StarzGeneratedArtwork(
                                                        seed = "sc_${sc.first}_$idx",
                                                        title = sc.first,
                                                        kind = ArtworkKind.COVER,
                                                        accentHex = sc.second,
                                                        widthPx = 110,
                                                        heightPx = 110,
                                                        modifier = Modifier.size(54.dp)
                                                    )
                                                    Text(
                                                        sc.first,
                                                        color = Color.White,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        lineHeight = 14.sp,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Top Banner: New Music Friday / Nova Spotlight
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF1E3A2F), Color(0xFF1E1B4B))
                                            )
                                        )
                                        .clickable { currentSongIndex = 0; isPlaying = true }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StarzGeneratedArtwork(
                                        seed = "nmf_${gameState.artist.stageName}",
                                        title = "New Music Friday",
                                        subtitle = gameState.artist.stageName,
                                        kind = ArtworkKind.COVER,
                                        accentHex = "#1ED760",
                                        widthPx = 180,
                                        heightPx = 180,
                                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("NEW MUSIC FRIDAY", color = spotGreen, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                                        Text("${gameState.artist.stageName} à la une", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("${Lot1Catalog.formatCompactNumber(gameState.artist.totalStreams)} streams · ${gameState.songs.size} titres", color = mutedText, fontSize = 11.5.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(spotGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon(if (isPlaying) "pause" else "play", Color.Black, size = 16.dp)
                                    }
                                }

                                // Horizontal Carousel: Playlists Éditoriales (Borderless square covers!)
                                Text("Playlists Éditoriales", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                val edPlaylists = catalogs.appsCatalog.playlists.ifEmpty { emptyList() }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val fallbackNames = listOf("Rap Français", "Afro Hits", "New Music Friday", "Pop Urbaine", "Top 50 Monde")
                                    if (edPlaylists.isNotEmpty()) {
                                        edPlaylists.forEachIndexed { idx, pl ->
                                            val pitched = pl.id in gameState.pitchedPlaylistIds
                                            Column(
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .clickable { if (!pitched) onPitchPlaylist(pl.id) else activeTab = "artist" },
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                StarzGeneratedArtwork(
                                                    seed = "pl_${pl.id}",
                                                    title = pl.name,
                                                    subtitle = "Éditorial",
                                                    kind = ArtworkKind.COVER,
                                                    accentHex = listOf("#1ED760", "#8B5CF6", "#EC4899", "#F59E0B", "#0EA5E9")[idx % 5],
                                                    widthPx = 240,
                                                    heightPx = 240,
                                                    modifier = Modifier.size(136.dp).clip(RoundedCornerShape(4.dp))
                                                )
                                                Text(pl.name, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    if (pitched) "Pitché ✓ · +${pl.boostPct}%" else "Boost +${pl.boostPct}%",
                                                    color = if (pitched) spotGreen else mutedText,
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else {
                                        fallbackNames.forEachIndexed { idx, name ->
                                            Column(
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .clickable { activeTab = "artist" },
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                StarzGeneratedArtwork(
                                                    seed = "ed_fb_$idx",
                                                    title = name,
                                                    kind = ArtworkKind.COVER,
                                                    accentHex = listOf("#1ED760", "#8B5CF6", "#EC4899", "#F59E0B", "#0EA5E9")[idx % 5],
                                                    widthPx = 240,
                                                    heightPx = 240,
                                                    modifier = Modifier.size(136.dp).clip(RoundedCornerShape(4.dp))
                                                )
                                                Text(name, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                // Artistes populaires (Circular Spotify Artist avatars!)
                                Text("Artistes populaires", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    gameState.rivals.take(8).forEach { r ->
                                        val follow = r.handle in gameState.followedHandles
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .width(102.dp)
                                                .clickable { selectedArtistName = if (selectedArtistName == r.name) null else r.name }
                                        ) {
                                            StarzGeneratedAvatar(r.id, r.name, accentHex = "#1ED760", sizeDp = 96.dp)
                                            Text(r.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                if (follow) "Suivi ✓" else "+ Suivre",
                                                color = if (follow) spotGreen else mutedText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable { onToggleFollowArtist(r.handle) }
                                            )
                                        }
                                    }
                                }
                                if (selectedArtistName != null) {
                                    val r = gameState.rivals.firstOrNull { it.name == selectedArtistName }
                                    if (r != null) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(surfaceTile)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text("${r.name} · ${r.genreId.uppercase()}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text("${Lot1Catalog.formatCompactNumber(r.monthlyListeners)} auditeurs/mois · ${r.city}", color = mutedText, fontSize = 12.sp)
                                            Text("Fans : ${Lot1Catalog.formatCompactNumber(r.fans)} · Streams : ${Lot1Catalog.formatCompactNumber(r.totalStreams)}", color = spotGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Mes Projets & Singles Carousel
                                Text("Mes Projets & Singles", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (gameState.projects.isNotEmpty()) {
                                        gameState.projects.forEach { proj ->
                                            Column(
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .clickable { activeTab = "artist" },
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(modifier = Modifier.size(136.dp).clip(RoundedCornerShape(4.dp))) {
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
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color.Black.copy(alpha = 0.7f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(proj.format.uppercase(), color = spotGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Text(proj.title, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${Lot1Catalog.formatCompactNumber(proj.totalStreams)} écoutes", color = mutedText, fontSize = 11.sp)
                                            }
                                        }
                                    } else {
                                        playableQueue.take(5).forEachIndexed { i, tr ->
                                            val song = gameState.songs.firstOrNull { it.id == tr.first }
                                            Column(
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .clickable { currentSongIndex = i; progress = 0f; isPlaying = true },
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(modifier = Modifier.size(136.dp).clip(RoundedCornerShape(4.dp))) {
                                                    StarzGeneratedArtwork(
                                                        seed = "single_${tr.first}",
                                                        title = tr.second,
                                                        kind = ArtworkKind.COVER,
                                                        accentHex = song?.coverColorHex ?: "#1ED760",
                                                        widthPx = 220,
                                                        heightPx = 220,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .padding(6.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color.Black.copy(alpha = 0.7f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(if (song?.projectId != null) "ALBUM" else "SINGLE", color = spotGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Text(tr.second, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(tr.third.first, color = mutedText, fontSize = 11.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                // Catalogue & Part d'écoutes
                                Text("Catalogue & Part d'écoutes", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                val totalCatalogStreams = gameState.songs.sumOf { it.totalStreams }.coerceAtLeast(1L)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    playableQueue.take(8).forEachIndexed { i, tr ->
                                        val fav = tr.first in gameState.favoriteSongIds
                                        val song = gameState.songs.firstOrNull { it.id == tr.first }
                                        val streams = song?.totalStreams ?: (2400L * (6 - i).coerceAtLeast(1))
                                        val revenueEur = (streams / 250L).coerceAtLeast(if (streams > 0) 4L else 0L)
                                        val shareRatio = (streams.toFloat() / totalCatalogStreams.toFloat()).coerceIn(0.08f, 1f)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { currentSongIndex = i; progress = 0f; isPlaying = true },
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                                            ) {
                                                StarzGeneratedArtwork(
                                                    seed = "alltify_${tr.first}",
                                                    title = tr.second,
                                                    kind = ArtworkKind.COVER,
                                                    accentHex = song?.coverColorHex ?: "#1ED760",
                                                    widthPx = 120,
                                                    heightPx = 120,
                                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(4.dp))
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        tr.second,
                                                        color = if (i == safeIdx && isPlaying) spotGreen else Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        "${Lot1Catalog.formatCompactNumber(streams)} streams · +${Lot1Catalog.formatCurrencyEuro(revenueEur)}",
                                                        color = mutedText,
                                                        fontSize = 11.5.sp
                                                    )
                                                }
                                                StarzIcon(
                                                    if (fav) "heart_fill" else "heart",
                                                    if (fav) spotGreen else mutedText,
                                                    size = 19.dp,
                                                    modifier = Modifier.clickable { onToggleFavoriteSong(tr.first) }
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(surfaceTile)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(shareRatio)
                                                        .fillMaxHeight()
                                                        .background(spotGreen)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Profil Artiste Vérifié Promo Card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(surfaceTile)
                                        .clickable { activeTab = "artist" }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, "#1ED760", 48.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            StarzVerifiedBadge(tint = spotBlue, sizeDp = 13)
                                            Text("Artiste vérifié", color = spotBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(gameState.artist.stageName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners)} auditeurs mensuels",
                                            color = mutedText,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(spotGreen)
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text("Ma page", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    "search" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable(onClick = onBack))
                                Text("Rechercher", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            // Authentic Spotify bright search pill
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StarzIcon("search", Color.Black, size = 18.dp)
                                Box(modifier = Modifier.weight(1f)) {
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                        cursorBrush = SolidColor(spotGreen),
                                        decorationBox = { inner ->
                                            if (searchQuery.isEmpty()) Text("Que souhaitez-vous écouter ?", color = Color(0xFF52525B), fontSize = 13.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    StarzIcon("close", Color.Black, size = 16.dp, modifier = Modifier.clickable { searchQuery = "" })
                                }
                            }

                            val hits = playableQueue.filter {
                                searchQuery.isBlank() || it.second.contains(searchQuery, true) || it.third.first.contains(searchQuery, true)
                            }
                            hits.forEachIndexed { i, tr ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { currentSongIndex = i; isPlaying = true; fullPlayerOpen = true }
                                        .padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StarzGeneratedArtwork("sr_${tr.first}", tr.second, kind = ArtworkKind.COVER, accentHex = "#1ED760", widthPx = 100, heightPx = 100, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr.second, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(tr.third.first, color = mutedText, fontSize = 12.sp)
                                    }
                                    StarzIcon("play", mutedText, size = 16.dp)
                                }
                            }

                            Text("Playlists éditoriales", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            catalogs.appsCatalog.playlists.filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) }.forEach { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(surfaceTile)
                                        .clickable { onPitchPlaylist(pl.id) }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pl.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("+${pl.boostPct}%", color = spotGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    "library" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable(onClick = onBack))
                                StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, "#1ED760", 30.dp)
                                Text("Bibliothèque", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(surfaceTile)
                                        .padding(12.dp)
                                ) {
                                    BasicTextField(
                                        value = newPlaylistName,
                                        onValueChange = { newPlaylistName = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                                        cursorBrush = SolidColor(spotGreen),
                                        decorationBox = { inner ->
                                            if (newPlaylistName.isEmpty()) Text("Nom de la playlist…", color = mutedText, fontSize = 12.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(spotGreen)
                                        .clickable {
                                            if (newPlaylistName.isNotBlank()) {
                                                onCreatePlaylist(newPlaylistName.trim(), "Playlist créée dans Alltify")
                                                newPlaylistName = ""
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Text("Créer", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Liked Songs Tile
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFFA7F3D0)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("heart_fill", Color.White, size = 22.dp)
                                }
                                Column {
                                    Text("Titres likés", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("Playlist • ${gameState.favoriteSongIds.size} titre(s)", color = mutedText, fontSize = 12.sp)
                                }
                            }

                            gameState.userPlaylists.forEach { pl ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(surfaceTile)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                            Text("${pl.songIds.size} titre(s) · ${pl.description}", color = mutedText, fontSize = 11.5.sp)
                                        }
                                        StarzIcon("trash", Color(0xFFF87171), size = 16.dp, modifier = Modifier.clickable { onDeletePlaylist(pl.id) })
                                    }
                                    val firstAvailable = gameState.songs.firstOrNull { it.id !in pl.songIds }
                                    if (firstAvailable != null) {
                                        Text(
                                            "+ Ajouter \"${firstAvailable.title}\"",
                                            color = spotGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable { onAddSongToPlaylist(pl.id, firstAvailable.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Authentic Spotify Verified Artist Profile Tab ("artist")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                        ) {
                            StarzGeneratedArtwork(
                                seed = "artist_banner_${gameState.playerId}",
                                title = gameState.artist.stageName,
                                kind = ArtworkKind.BACKSTAGE,
                                accentHex = gameState.avatar3d.neonAccentHex,
                                widthPx = 640,
                                heightPx = 380,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, bgSpotify)
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .statusBarsPadding()
                                    .padding(12.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .clickable(onClick = onBack),
                                contentAlignment = Alignment.Center
                            ) {
                                StarzIcon("back", Color.White, size = 18.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StarzVerifiedBadge(tint = spotBlue, sizeDp = 15)
                                    Text("Artiste vérifié", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    gameState.artist.stageName,
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.8).sp
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                "${Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners)} auditeurs mensuels",
                                color = mutedText,
                                fontSize = 13.sp
                            )

                            // Spotify Artist Controls Row (Follow pill + Shuffle + Green #1ED760 Play Circle)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(surfaceTile)
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            "${Lot1Catalog.formatCompactNumber(gameState.artist.totalStreams)} streams · ${Lot1Catalog.formatCompactNumber(gameState.artist.uniqueListeners)} auditeurs uniques",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    StarzIcon("more_horiz", mutedText, size = 20.dp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    StarzIcon("shuffle", if (shuffle) spotGreen else mutedText, size = 22.dp, modifier = Modifier.clickable { shuffle = !shuffle })
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(spotGreen)
                                            .clickable { isPlaying = !isPlaying },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon(if (isPlaying) "pause" else "play", Color.Black, size = 22.dp)
                                    }
                                }
                            }

                            // Numbered Spotify "Populaires" Top 5 Track List
                            Text("Populaires", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            playableQueue.take(5).forEachIndexed { idx, tr ->
                                val song = gameState.songs.firstOrNull { it.id == tr.first }
                                val streams = song?.totalStreams ?: (45_000L - idx * 7_500L)
                                val active = idx == safeIdx && isPlaying
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { currentSongIndex = idx; progress = 0f; isPlaying = true }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        color = if (active) spotGreen else Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(16.dp)
                                    )
                                    StarzGeneratedArtwork(
                                        seed = "pop_${tr.first}",
                                        title = tr.second,
                                        kind = ArtworkKind.COVER,
                                        accentHex = song?.coverColorHex ?: "#1ED760",
                                        widthPx = 100,
                                        heightPx = 100,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            tr.second,
                                            color = if (active) spotGreen else Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(Lot1Catalog.formatCompactNumber(streams), color = mutedText, fontSize = 12.sp)
                                    }
                                    StarzIcon("more_horiz", mutedText, size = 17.dp)
                                }
                            }

                            // Streams Evolution Chart
                            Text("Évolution des écoutes", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(surfaceTile)
                                    .padding(12.dp)
                            ) {
                                val chartVals = gameState.songs.take(6).map { it.weeklyStreams.toFloat().coerceAtLeast(10f) }.ifEmpty { listOf(12f, 28f, 44f, 36f) }
                                val chartLabels = gameState.songs.take(6).map { it.title.take(5) }.ifEmpty { listOf("S1", "S2", "S3", "S4") }
                                StarzBarChart(chartVals, chartLabels, spotGreen)
                            }

                            // Playlist Pitching
                            Text("Pitch Playlists Éditoriales", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            catalogs.appsCatalog.playlists.forEach { pl ->
                                val pitched = pl.id in gameState.pitchedPlaylistIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(surfaceTile)
                                        .clickable { if (!pitched) onPitchPlaylist(pl.id) }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Text("Qualité min ${pl.minQuality} · Boost +${pl.boostPct}%", color = mutedText, fontSize = 11.sp)
                                    }
                                    Text(if (pitched) "PITCHÉ ✓" else "PITCHER", color = if (pitched) spotGreen else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Spotify Mini-Player right above bottom nav bar (with 2.dp progress line at bottom edge!)
            val isFavMini = currentTrack.first in gameState.favoriteSongIds
            val miniHex = gameState.songs.firstOrNull { it.id == currentTrack.first }?.coverColorHex ?: "#1ED760"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF282828))
                    .clickable { fullPlayerOpen = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StarzGeneratedArtwork(
                        seed = "alltify_${currentTrack.first}",
                        title = currentTrack.second,
                        kind = ArtworkKind.COVER,
                        accentHex = miniHex,
                        widthPx = 100,
                        heightPx = 100,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentTrack.second, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(currentTrack.third.first, color = mutedText, fontSize = 11.sp, maxLines = 1)
                    }
                    StarzIcon(
                        if (isFavMini) "heart_fill" else "heart",
                        if (isFavMini) spotGreen else Color.White,
                        size = 20.dp,
                        modifier = Modifier.clickable { onToggleFavoriteSong(currentTrack.first) }
                    )
                    StarzIcon(
                        if (isPlaying) "pause" else "play",
                        Color.White,
                        size = 22.dp,
                        modifier = Modifier.clickable { isPlaying = !isPlaying }
                    )
                }
                // Thin 2.dp Spotify playback progress line along the very bottom edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                            .height(2.dp)
                            .background(Color.White)
                    )
                }
            }

            // Authentic Spotify Dark Bottom Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0A0A))
                    .padding(vertical = 8.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple("home", "Accueil", "home"),
                    Triple("search", "Rechercher", "search"),
                    Triple("library", "Bibliothèque", "layers"),
                    Triple("artist", "Artiste", "chart")
                ).forEach { (id, lbl, icon) ->
                    val sel = activeTab == id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = id; selectedArtistName = null }
                    ) {
                        StarzIcon(icon, if (sel) Color.White else mutedText, size = 21.dp)
                        Text(
                            lbl,
                            color = if (sel) Color.White else mutedText,
                            fontSize = 10.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
