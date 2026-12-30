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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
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
    val category: String, // "Clip 4K" | "Shorts" | "Interview" | "Coulisses" | "Lives"
    val accentHex: String,
    val secondaryHex: String
)

/**
 * Full Native AllTub (YouTube-like) Music Video & Documentary Platform:
 * Tout / Clip 4K / Shorts / Interview filters, 2-column vertical 9:16 Shorts grid,
 * distinct Clips 4K / Coulisses / Lives acoustiques sections, and interactive S'abonner button.
 */
@Composable
fun AllTubApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPublishVideo: (caption: String, soundTitle: String, hashtag: String) -> Unit,
    onToggleSubscribe: (handle: String) -> Unit = {}
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFFEF4444)
    var activeTab by remember { mutableStateOf("home") }
    var category by remember { mutableStateOf("Tout") }
    var playingVideoId by remember { mutableStateOf<String?>(null) }
    var isPaused by remember { mutableStateOf(false) }
    var uploadTitle by remember { mutableStateOf("") }

    val videos = remember(gameState.songs, gameState.rivals, gameState.artist.stageName) {
        val playerHandle = "@${gameState.artist.stageName.lowercase().replace(" ", "")}"
        val playerClips = gameState.songs.mapIndexed { i, s ->
            TubVideoItem(
                id = "tub_p_${s.id}",
                title = "${s.title} ${if (s.hasClip) "(Clip 4K Officiel)" else "(Visualiser 4K)"}",
                channel = gameState.artist.stageName,
                channelHandle = playerHandle,
                views = (s.totalStreams / 3L).coerceAtLeast(320L),
                duration = "${(s.durationSec / 60)}:${(s.durationSec % 60).toString().padStart(2, '0')}",
                category = "Clip 4K",
                accentHex = s.coverColorHex,
                secondaryHex = if (i % 2 == 0) "#0F172A" else "#1E1B4B"
            )
        }
        val shortsList = listOf(
            TubVideoItem("tub_sh_1", "Extrait Studio #Short", gameState.artist.stageName, playerHandle, 28_400L, "0:32", "Shorts", "#EF4444", "#0F172A"),
            TubVideoItem("tub_sh_2", "Soundcheck Arena", gameState.rivals.firstOrNull()?.name ?: "Mila Vance", gameState.rivals.firstOrNull()?.handle ?: "@milavance", 64_200L, "0:28", "Shorts", "#8B5CF6", "#1E1B4B"),
            TubVideoItem("tub_sh_3", "Backstage 60s", gameState.rivals.getOrNull(1)?.name ?: "Kylian O.", gameState.rivals.getOrNull(1)?.handle ?: "@kyliano", 41_900L, "0:45", "Shorts", "#EC4899", "#0F172A"),
            TubVideoItem("tub_sh_4", "Acoustic Riff", gameState.rivals.getOrNull(2)?.name ?: "Soraia", gameState.rivals.getOrNull(2)?.handle ?: "@soraia", 19_800L, "0:24", "Shorts", "#10B981", "#090D16")
        )
        val rivalTemplates = listOf(
            Triple("Clip Officiel 4K · Horizon", "Clip 4K", "3:42"),
            Triple("Interview Exclusive · Parcours", "Interview", "14:18"),
            Triple("Coulisses World Tour (Docu)", "Coulisses", "11:05"),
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
                accentHex = listOf("#7C3AED", "#EC4899", "#0EA5E9", "#10B981", "#F59E0B", "#EF4444")[i % 6],
                secondaryHex = "#0B1020"
            )
        }
        playerClips + shortsList + rivalClips
    }

    val playing = videos.firstOrNull { it.id == playingVideoId }

    val tabs = listOf(
        AppTabItem("home", "Accueil", "home"),
        AppTabItem("upload", "Publier", "plus"),
        AppTabItem("channel", "Chaîne", "video")
    )

    StarzAppChrome(
        title = "AllTub",
        subtitle = "${Lot1Catalog.formatCompactNumber(gameState.artist.fans)} abonnés chaîne",
        accentColor = accent,
        isOnline = isOnline,
        onBack = { if (playingVideoId != null) playingVideoId = null else onBack() },
        tabs = tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it; playingVideoId = null }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (playing != null) {
                val subbed = playing.channelHandle in gameState.followedHandles
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(22.dp))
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
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon(if (isPaused) "play" else "pause", Color.White, size = 24.dp)
                    }
                    StarzAnimatedEqualizer(
                        isPlaying = !isPaused,
                        barColor = accent,
                        barCount = 14,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(width = 64.dp, height = 24.dp)
                    )
                }
                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(playing.title, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StarzGeneratedAvatar(playing.channel, playing.channel, playing.accentHex, 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playing.channel, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${Lot1Catalog.formatCompactNumber(playing.views)} vues · ${playing.category}", color = p.textMuted, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (subbed) p.glassSubtleBg else accent)
                                    .border(1.dp, if (subbed) p.glassBorder else accent, RoundedCornerShape(999.dp))
                                    .clickable { onToggleSubscribe(playing.channelHandle) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (subbed) "Abonné ✓" else "S'abonner",
                                    color = if (subbed) p.textPrimary else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                "home" -> {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Tout", "Clip 4K", "Shorts", "Interview", "Coulisses").forEach { cat ->
                            val sel = category == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) accent else p.glassSubtleBg)
                                    .border(1.dp, if (sel) accent else p.glassSubtleBorder, RoundedCornerShape(999.dp))
                                    .clickable { category = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(cat, color = if (sel) Color.White else p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    @Composable
                    fun renderVideoCard(vid: TubVideoItem) {
                        val subbed = vid.channelHandle in gameState.followedHandles
                        LiquidGlassCard(
                            cornerRadius = 20.dp,
                            onClick = { playingVideoId = vid.id; isPaused = false },
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                        .clip(RoundedCornerShape(15.dp))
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
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(vid.duration, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    StarzGeneratedAvatar(vid.channel, vid.channel, vid.accentHex, 34.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vid.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${vid.channel} · ${Lot1Catalog.formatCompactNumber(vid.views)} vues", color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (subbed) p.glassSubtleBg else accent.copy(alpha = 0.22f))
                                            .border(1.dp, if (subbed) p.glassBorder else accent, RoundedCornerShape(999.dp))
                                            .clickable { onToggleSubscribe(vid.channelHandle) }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            if (subbed) "Abonné ✓" else "S'abonner",
                                            color = if (subbed) p.textSecondary else accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    @Composable
                    fun renderShortsGrid(items: List<TubVideoItem>) {
                        items.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { sh ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(215.dp)
                                            .clip(RoundedCornerShape(18.dp))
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
                                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            StarzIcon("play", Color.White, size = 13.dp)
                                        }
                                        Column(
                                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(sh.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${Lot1Catalog.formatCompactNumber(sh.views)} vues", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (category == "Tout") {
                        val clips4k = videos.filter { it.category == "Clip 4K" }
                        val shorts = videos.filter { it.category == "Shorts" }
                        val backstage = videos.filter { it.category == "Coulisses" || it.category == "Interview" }
                        val lives = videos.filter { it.category == "Lives" }

                        if (clips4k.isNotEmpty()) {
                            Text("Clips 4K", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            clips4k.forEach { renderVideoCard(it) }
                        }
                        if (shorts.isNotEmpty()) {
                            Text("Shorts", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            renderShortsGrid(shorts)
                        }
                        if (backstage.isNotEmpty()) {
                            Text("Coulisses & Interviews", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            backstage.forEach { renderVideoCard(it) }
                        }
                        if (lives.isNotEmpty()) {
                            Text("Lives acoustiques", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            lives.forEach { renderVideoCard(it) }
                        }
                    } else if (category == "Shorts") {
                        val shorts = videos.filter { it.category == "Shorts" }
                        renderShortsGrid(shorts)
                    } else {
                        val filtered = videos.filter { it.category == category }
                        if (filtered.isEmpty()) {
                            StarzEmptyState("video", "Aucune vidéo $category", "Publie un nouveau clip depuis l'onglet Publier.", accent)
                        } else {
                            filtered.forEach { renderVideoCard(it) }
                        }
                    }
                }

                "upload" -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Publier une vidéo AllTub", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                BasicTextField(
                                    value = uploadTitle,
                                    onValueChange = { uploadTitle = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(accent),
                                    decorationBox = { inner ->
                                        if (uploadTitle.isEmpty()) Text("Titre (ex: Live Studio Acoustique)", color = p.textMuted, fontSize = 12.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accent)
                                    .clickable {
                                        val title = uploadTitle.trim().ifBlank { "Session Live ${gameState.artist.stageName}" }
                                        onPublishVideo(title, "Son officiel", "#AllTub")
                                        uploadTitle = ""
                                        activeTab = "home"
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Mettre en ligne", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                else -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarzGeneratedAvatar(gameState.artist.stageName, gameState.artist.stageName, gameState.avatar3d.neonAccentHex, 52.dp)
                                Column {
                                    Text(gameState.artist.stageName, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${Lot1Catalog.formatCompactNumber(gameState.artist.fans)} abonnés · ${gameState.songs.size} vidéos/visualisers", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            StarzBarChart(
                                values = listOf(12f, 28f, 22f, 44f, 62f, (gameState.artist.hype.toFloat()).coerceAtLeast(18f)),
                                labels = listOf("S1", "S2", "S3", "S4", "S5", "S6"),
                                barColor = accent
                            )
                        }
                    }
                }
            }
        }
    }
}
