package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzAnimatedEqualizer
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog

private data class TubVideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val channelHandle: String,
    val views: Long,
    val duration: String,
    val category: String, // "Clips 4K" | "Shorts" | "Interviews" | "Coulisses" | "Lives"
    val timeAgo: String,
    val accentHex: String,
    val secondaryHex: String
)

/**
 * 100% YouTube-faithful AllTub Platform:
 * - Dark #0F0F0F YouTube Mobile surface with red Play emblem + "AllTub" header, Search toggle & Avatar
 * - Horizontal rounded-8px filter chips ("Tous", "Clips 4K", "Shorts", "Interviews", "Coulisses")
 * - Full-bleed edge-to-edge 16:9 thumbnails with dark duration pill, 36dp channel avatar & 2-line title below
 * - 2-column 9:16 Shorts shelf, interactive 16:9 player with white pill "S'abonner" button & dark YouTube bottom nav
 * - Channel tab ("channel") with top banner, avatar, stats, Subscribe CTA, and underline tabs.
 */
@Composable
fun AllTubApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPublishVideo: (caption: String, soundTitle: String, hashtag: String) -> Unit,
    onToggleSubscribe: (handle: String) -> Unit = {}
) {
    val bgYoutube = Color(0xFF0F0F0F)
    val chipSurface = Color(0xFF272727)
    val dividerColor = Color(0xFF272727)
    val ytRed = Color(0xFFFF0000)
    val mutedText = Color(0xFFAAAAAA)

    var activeTab by remember { mutableStateOf("home") } // "home" | "upload" | "channel"
    var category by remember { mutableStateOf("Tous") }
    var channelSubTab by remember { mutableStateOf("Accueil") } // "Accueil" | "Vidéos" | "Shorts" | "Statistiques"
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var playingVideoId by remember { mutableStateOf<String?>(null) }
    var isPaused by remember { mutableStateOf(false) }
    var likedVideoIds by remember { mutableStateOf(setOf<String>()) }
    var uploadTitle by remember { mutableStateOf("") }

    val videos = remember(gameState.songs, gameState.rivals, gameState.artist.stageName) {
        val playerHandle = "@${gameState.artist.stageName.lowercase().replace(" ", "")}"
        val playerClips = gameState.songs.mapIndexed { i, s ->
            TubVideoItem(
                id = "tub_p_${s.id}",
                title = "${s.title} ${if (s.hasClip) "(Clip Officiel 4K)" else "(Visualiser Officiel)"}",
                channel = gameState.artist.stageName,
                channelHandle = playerHandle,
                views = (s.totalStreams / 3L).coerceAtLeast(320L),
                duration = "${(s.durationSec / 60)}:${(s.durationSec % 60).toString().padStart(2, '0')}",
                category = "Clips 4K",
                timeAgo = "il y a ${i + 1} j",
                accentHex = s.coverColorHex,
                secondaryHex = if (i % 2 == 0) "#0F172A" else "#1E1B4B"
            )
        }
        val shortsList = listOf(
            TubVideoItem("tub_sh_1", "Extrait Studio #Short", gameState.artist.stageName, playerHandle, 28_400L, "0:32", "Shorts", "il y a 1 j", "#EF4444", "#0F172A"),
            TubVideoItem("tub_sh_2", "Soundcheck Arena", gameState.rivals.firstOrNull()?.name ?: "Mila Vance", gameState.rivals.firstOrNull()?.handle ?: "@milavance", 64_200L, "0:28", "Shorts", "il y a 2 j", "#8B5CF6", "#1E1B4B"),
            TubVideoItem("tub_sh_3", "Backstage 60s", gameState.rivals.getOrNull(1)?.name ?: "Kylian O.", gameState.rivals.getOrNull(1)?.handle ?: "@kyliano", 41_900L, "0:45", "Shorts", "il y a 3 j", "#EC4899", "#0F172A"),
            TubVideoItem("tub_sh_4", "Acoustic Riff", gameState.rivals.getOrNull(2)?.name ?: "Soraia", gameState.rivals.getOrNull(2)?.handle ?: "@soraia", 19_800L, "0:24", "Shorts", "il y a 5 j", "#10B981", "#090D16")
        )
        val rivalTemplates = listOf(
            Triple("Clip Officiel 4K · Horizon", "Clips 4K", "3:42"),
            Triple("Interview Exclusive · Parcours & Vision", "Interviews", "14:18"),
            Triple("Coulisses World Tour (Documentaire)", "Coulisses", "11:05"),
            Triple("Live Acoustique Studio Bastille", "Lives", "6:54"),
            Triple("Session Live Acoustique · Zénith", "Lives", "8:20"),
            Triple("Coulisses : Création de l'Album", "Coulisses", "16:10")
        )
        val rivalClips = gameState.rivals.take(6).mapIndexed { i, r ->
            val tpl = rivalTemplates[i % rivalTemplates.size]
            TubVideoItem(
                id = "tub_r_${r.id}",
                title = "${tpl.first} (${r.name})",
                channel = r.name,
                channelHandle = r.handle.ifBlank { "@${r.name.lowercase().replace(" ", "")}" },
                views = (r.fans / 4L).coerceAtLeast(12_000L),
                duration = tpl.third,
                category = tpl.second,
                timeAgo = "il y a ${i + 2} j",
                accentHex = listOf("#7C3AED", "#EC4899", "#0EA5E9", "#10B981", "#F59E0B", "#EF4444")[i % 6],
                secondaryHex = "#0B1020"
            )
        }
        playerClips + shortsList + rivalClips
    }

    val playing = videos.firstOrNull { it.id == playingVideoId }
    val playerHandle = "@${gameState.artist.stageName.lowercase().replace(" ", "")}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgYoutube)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // YouTube Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StarzIcon(
                    "back",
                    Color.White,
                    size = 20.dp,
                    strokeWidthDp = 2.2f,
                    modifier = Modifier.clickable {
                        if (playingVideoId != null) playingVideoId = null else onBack()
                    }
                )
                // Signature YouTube Red rounded rectangle Play icon + "AllTub"
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 21.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ytRed),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("play", Color.White, size = 12.dp, strokeWidthDp = 2.6f)
                }
                Text(
                    "AllTub",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StarzIcon(
                    "search",
                    Color.White,
                    size = 20.dp,
                    modifier = Modifier.clickable { searchOpen = !searchOpen }
                )
                Box(modifier = Modifier.clickable { activeTab = "channel"; playingVideoId = null }) {
                    StarzGeneratedAvatar(
                        seed = gameState.playerId,
                        name = gameState.artist.stageName,
                        accentHex = "#EF4444",
                        sizeDp = 28.dp
                    )
                }
            }
        }

        if (searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(chipSurface)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StarzIcon("search", mutedText, size = 16.dp)
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(Color.White),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) Text("Rechercher sur AllTub…", color = mutedText, fontSize = 13.sp)
                        inner()
                    },
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotEmpty()) {
                    StarzIcon("close", mutedText, size = 15.dp, modifier = Modifier.clickable { searchQuery = "" })
                }
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            @Composable
            fun renderEdgeToEdgeVideo(vid: TubVideoItem) {
                val subbed = vid.channelHandle in gameState.followedHandles
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { playingVideoId = vid.id; isPaused = false }
                ) {
                    // Full-width edge-to-edge 16:9 thumbnail
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        StarzGeneratedArtwork(
                            seed = vid.id,
                            title = vid.title,
                            subtitle = vid.channel,
                            kind = ArtworkKind.THUMBNAIL,
                            accentHex = vid.accentHex,
                            secondaryHex = vid.secondaryHex,
                            widthPx = 640,
                            heightPx = 360,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.8f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(vid.duration, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Video info row below thumbnail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StarzGeneratedAvatar(vid.channel, vid.channel, vid.accentHex, 36.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                vid.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${vid.channel} • ${Lot1Catalog.formatCompactNumber(vid.views)} vues • ${vid.timeAgo}",
                                color = mutedText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (vid.channelHandle != playerHandle) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (subbed) chipSurface else Color.White)
                                    .clickable { onToggleSubscribe(vid.channelHandle) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    if (subbed) "Abonné" else "S'abonner",
                                    color = if (subbed) Color.White else Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            StarzIcon("more_horiz", Color.White, size = 18.dp)
                        }
                    }
                }
            }

            @Composable
            fun renderShortsShelf(items: List<TubVideoItem>) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ytRed),
                            contentAlignment = Alignment.Center
                        ) {
                            StarzIcon("flash", Color.White, size = 13.dp)
                        }
                        Text("Shorts", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    items.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { sh ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(9f / 14f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { playingVideoId = sh.id; isPaused = false }
                                ) {
                                    StarzGeneratedArtwork(
                                        seed = sh.id,
                                        title = sh.title,
                                        subtitle = sh.channel,
                                        kind = ArtworkKind.BACKSTAGE,
                                        accentHex = sh.accentHex,
                                        secondaryHex = sh.secondaryHex,
                                        widthPx = 320,
                                        heightPx = 540,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            sh.title,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${Lot1Catalog.formatCompactNumber(sh.views)} vues",
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (playing != null) {
                val subbed = playing.channelHandle in gameState.followedHandles
                val isLiked = playing.id in likedVideoIds

                // 16:9 Active Video Player
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clickable { isPaused = !isPaused }
                ) {
                    StarzGeneratedArtwork(
                        seed = playing.id,
                        title = playing.title,
                        subtitle = "${playing.channel} · ${playing.duration}",
                        kind = ArtworkKind.THUMBNAIL,
                        accentHex = playing.accentHex,
                        secondaryHex = playing.secondaryHex,
                        widthPx = 640,
                        heightPx = 360,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon(if (isPaused) "play" else "pause", Color.White, size = 24.dp)
                    }
                    StarzAnimatedEqualizer(
                        isPlaying = !isPaused,
                        barColor = ytRed,
                        barCount = 12,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(width = 56.dp, height = 22.dp)
                    )
                    // Thin YouTube red progress bar along bottom edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .height(3.dp)
                                .background(ytRed)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(playing.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                        Text(
                            "${Lot1Catalog.formatCompactNumber(playing.views)} vues  ${playing.timeAgo}  #${playing.category.replace(" ", "")}",
                            color = mutedText,
                            fontSize = 12.sp
                        )
                    }

                    // Channel Row + White Pill S'abonner CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StarzGeneratedAvatar(playing.channel, playing.channel, playing.accentHex, 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(playing.channel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                StarzVerifiedBadge(tint = mutedText, sizeDp = 12)
                            }
                            Text(playing.channelHandle, color = mutedText, fontSize = 11.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (subbed) chipSurface else Color.White)
                                .clickable { onToggleSubscribe(playing.channelHandle) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                if (subbed) "Abonné" else "S'abonner",
                                color = if (subbed) Color.White else Color.Black,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Action Pills Row
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipSurface)
                                .clickable {
                                    likedVideoIds = if (isLiked) likedVideoIds - playing.id else likedVideoIds + playing.id
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StarzIcon(if (isLiked) "heart_fill" else "heart", if (isLiked) ytRed else Color.White, size = 15.dp)
                            Text(
                                Lot1Catalog.formatCompactNumber((playing.views / 12L) + if (isLiked) 1 else 0),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipSurface)
                                .clickable { playingVideoId = null }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StarzIcon("share", Color.White, size = 15.dp)
                            Text("Partager", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipSurface)
                                .clickable { playingVideoId = null }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StarzIcon("bookmark", Color.White, size = 15.dp)
                            Text("Enregistrer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
                Text(
                    "À suivre",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
                videos.filter { it.id != playing.id && it.category != "Shorts" }.take(4).forEach { nextVid ->
                    renderEdgeToEdgeVideo(nextVid)
                }
            } else {
                when (activeTab) {
                    "home" -> {
                        // Horizontal YouTube Filter Chips Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Tous", "Clips 4K", "Shorts", "Interviews", "Coulisses").forEach { cat ->
                                val sel = category == cat
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) Color.White else chipSurface)
                                        .clickable { category = cat }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        cat,
                                        color = if (sel) bgYoutube else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        val searched = remember(videos, searchQuery) {
                            if (searchQuery.isBlank()) videos
                            else videos.filter {
                                it.title.contains(searchQuery, true) || it.channel.contains(searchQuery, true)
                            }
                        }

                        if (category == "Tous") {
                            val clips4k = searched.filter { it.category == "Clips 4K" }
                            val shorts = searched.filter { it.category == "Shorts" }
                            val otherLong = searched.filter { it.category == "Coulisses" || it.category == "Interviews" || it.category == "Lives" }

                            clips4k.forEach { renderEdgeToEdgeVideo(it) }
                            if (shorts.isNotEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
                                renderShortsShelf(shorts)
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
                            }
                            otherLong.forEach { renderEdgeToEdgeVideo(it) }
                        } else if (category == "Shorts") {
                            val shorts = searched.filter { it.category == "Shorts" }
                            renderShortsShelf(shorts)
                        } else {
                            val filtered = searched.filter { it.category == category }
                            if (filtered.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StarzIcon("video", ytRed, size = 30.dp)
                                    Text("Aucune vidéo $category", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("Publie un nouveau clip depuis le bouton +.", color = mutedText, fontSize = 12.sp)
                                }
                            } else {
                                filtered.forEach { renderEdgeToEdgeVideo(it) }
                            }
                        }
                    }

                    "upload" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Mettre une vidéo en ligne", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(chipSurface)
                                    .padding(14.dp)
                            ) {
                                BasicTextField(
                                    value = uploadTitle,
                                    onValueChange = { uploadTitle = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                    cursorBrush = SolidColor(ytRed),
                                    decorationBox = { inner ->
                                        if (uploadTitle.isEmpty()) Text("Titre (ex: Live Studio Acoustique)", color = mutedText, fontSize = 13.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White)
                                    .clickable {
                                        val title = uploadTitle.trim().ifBlank { "Session Live ${gameState.artist.stageName}" }
                                        onPublishVideo(title, "Son officiel", "#AllTub")
                                        uploadTitle = ""
                                        activeTab = "home"
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Publier la vidéo", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    else -> {
                        // Authentic YouTube Channel Profile Tab
                        // Top Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        ) {
                            StarzGeneratedArtwork(
                                seed = "banner_${gameState.playerId}",
                                title = gameState.artist.stageName,
                                kind = ArtworkKind.BACKSTAGE,
                                accentHex = gameState.avatar3d.neonAccentHex,
                                widthPx = 640,
                                heightPx = 220,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, bgYoutube.copy(alpha = 0.72f))))
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                StarzGeneratedAvatar(gameState.artist.stageName, gameState.artist.stageName, gameState.avatar3d.neonAccentHex, 66.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(gameState.artist.stageName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        StarzVerifiedBadge(tint = mutedText, sizeDp = 15)
                                    }
                                    Text(
                                        "$playerHandle • ${Lot1Catalog.formatCompactNumber(gameState.artist.fans)} abonnés • ${gameState.songs.size} vidéos",
                                        color = mutedText,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Text(gameState.socialBio, color = Color(0xFFD4D4D8), fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)

                            // Full-width YouTube Subscribe / Studio pill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White)
                                    .clickable { activeTab = "upload" }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Publier sur la chaîne", color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Horizontal Channel Underline Tabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            listOf("Accueil", "Vidéos", "Shorts", "Statistiques").forEach { tab ->
                                val sel = channelSubTab == tab
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { channelSubTab = tab }
                                ) {
                                    Text(
                                        tab,
                                        color = if (sel) Color.White else mutedText,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(2.dp)
                                            .background(if (sel) Color.White else Color.Transparent)
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))

                        when (channelSubTab) {
                            "Shorts" -> {
                                renderShortsShelf(videos.filter { it.category == "Shorts" && it.channelHandle == playerHandle }.ifEmpty { videos.filter { it.category == "Shorts" }.take(2) })
                            }
                            "Statistiques" -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Audience chaîne (6 dernières semaines)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    StarzBarChart(
                                        values = listOf(12f, 28f, 22f, 44f, 62f, (gameState.artist.hype.toFloat()).coerceAtLeast(18f)),
                                        labels = listOf("S1", "S2", "S3", "S4", "S5", "S6"),
                                        barColor = ytRed
                                    )
                                }
                            }
                            else -> {
                                val ownVideos = videos.filter { it.channelHandle == playerHandle && it.category != "Shorts" }
                                if (ownVideos.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StarzIcon("video", mutedText, size = 28.dp)
                                        Text("Aucune vidéo publiée", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("Sort un morceau au Studio ou publie un Live.", color = mutedText, fontSize = 12.sp)
                                    }
                                } else {
                                    ownVideos.forEach { renderEdgeToEdgeVideo(it) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Authentic YouTube Dark Bottom Nav Bar
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(dividerColor))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgYoutube)
                .padding(vertical = 7.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "home"; category = "Tous"; playingVideoId = null }
            ) {
                StarzIcon("home", if (activeTab == "home" && category != "Shorts") Color.White else mutedText, size = 21.dp)
                Text(
                    "Accueil",
                    color = if (activeTab == "home" && category != "Shorts") Color.White else mutedText,
                    fontSize = 10.sp
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "home"; category = "Shorts"; playingVideoId = null }
            ) {
                StarzIcon("flash", if (activeTab == "home" && category == "Shorts") Color.White else mutedText, size = 21.dp)
                Text(
                    "Shorts",
                    color = if (activeTab == "home" && category == "Shorts") Color.White else mutedText,
                    fontSize = 10.sp
                )
            }
            // Centered YouTube "+" circle outline button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "upload"; playingVideoId = null },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.4.dp, if (activeTab == "upload") Color.White else Color(0xFFD4D4D8), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("plus", Color.White, size = 18.dp)
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "channel"; playingVideoId = null }
            ) {
                StarzIcon("user", if (activeTab == "channel") Color.White else mutedText, size = 21.dp)
                Text(
                    "Vous",
                    color = if (activeTab == "channel") Color.White else mutedText,
                    fontSize = 10.sp
                )
            }
        }
    }
}
