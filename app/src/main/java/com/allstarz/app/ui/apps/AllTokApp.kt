package com.allstarz.app.ui.apps

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzAnimatedEqualizer
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllTok (TikTok-like) Vertical Video Feed App:
 * VerticalPager feed w/ categories (Pour toi / Abos / Tendances / Musique / Artistes),
 * play/pause, likes, comments, follow, audio info, viral challenge creation flow, creator profile.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllTokApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onLaunchChallenge: (songId: String) -> Unit,
    onPublishVideo: (caption: String, soundTitle: String, hashtag: String) -> Unit,
    onToggleLikeVideo: (String) -> Unit,
    onToggleFollow: (handle: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF8B5CF6)
    var activeTab by remember { mutableStateOf("feed") }
    var category by remember { mutableStateOf("Pour toi") }
    var paused by remember { mutableStateOf(false) }
    var draftCaption by remember { mutableStateOf("") }
    var draftTag by remember { mutableStateOf("#AllTokMusic") }

    val categories = listOf("Pour toi", "Abos", "Tendances", "Musique", "Artistes")
    val videos = remember(gameState.allTokVideos, category) {
        if (category == "Pour toi") gameState.allTokVideos
        else gameState.allTokVideos.filter { it.category.equals(category, true) }.ifEmpty { gameState.allTokVideos }
    }

    val tabs = listOf(
        AppTabItem("feed", "Feed", "play"),
        AppTabItem("create", "Créer", "plus"),
        AppTabItem("profile", "Profil", "user")
    )

    StarzAppChrome(
        title = "AllTok",
        subtitle = "${gameState.viralChallengesCount} challenge(s) viraux lancés",
        accentColor = accent,
        isOnline = isOnline,
        onBack = onBack,
        tabs = tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it }
    ) {
        when (activeTab) {
            "feed" -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        categories.forEach { cat ->
                            LiquidGlassSubtleCard(
                                cornerRadius = 999.dp,
                                priority = category == cat,
                                onClick = { category = cat },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(cat, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (videos.isEmpty()) {
                        StarzEmptyState("play", "Aucun clip AllTok", "Crée ton premier extrait viral depuis l'onglet Créer.", accent)
                    } else {
                        val pagerState = rememberPagerState(pageCount = { videos.size })
                        VerticalPager(
                            state = pagerState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) { idx ->
                            val vid = videos[idx]
                            val liked = vid.id in gameState.likedPostIds
                            val followed = vid.authorHandle in gameState.followedHandles
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable { paused = !paused }
                            ) {
                                StarzGeneratedArtwork(
                                    seed = "alltok_${vid.id}_${vid.soundTitle}",
                                    title = vid.soundTitle,
                                    subtitle = vid.authorHandle,
                                    kind = ArtworkKind.BACKSTAGE,
                                    accentHex = vid.accentHex,
                                    secondaryHex = vid.secondaryHex,
                                    widthPx = 540,
                                    heightPx = 880,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.80f)
                                                )
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                ) {
                                    if (paused) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.48f))
                                                .align(Alignment.Center),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            StarzIcon("play", Color.White, size = 28.dp)
                                        }
                                    }

                                // Top badge
                                Text(
                                    text = "${vid.category.uppercase()} · ${vid.durationSec}s · ${idx + 1}/${videos.size}",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )

                                // Right action rail
                                Column(
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onToggleLikeVideo(vid.id) }) {
                                        StarzIcon(if (liked) "heart_fill" else "heart", if (liked) Color(0xFFF43F5E) else Color.White, size = 26.dp)
                                        Text(Lot1Catalog.formatCompactNumber(vid.likes.toLong()), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        StarzIcon("chat", Color.White, size = 24.dp)
                                        Text(Lot1Catalog.formatCompactNumber(vid.comments.toLong()), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        StarzIcon("share", Color.White, size = 24.dp)
                                        Text(Lot1Catalog.formatCompactNumber(vid.shares.toLong()), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Bottom left metadata
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.78f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(vid.authorHandle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        if (!vid.isPlayer) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (followed) Color.White.copy(alpha = 0.25f) else accent)
                                                    .clickable { onToggleFollow(vid.authorHandle) }
                                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                                            ) {
                                                Text(if (followed) "Suivi" else "Suivre", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                    }
                                    Text(vid.caption, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
                                    Text(vid.hashtag, color = Color(0xFFDDD6FE), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        StarzAnimatedEqualizer(
                                            isPlaying = !paused,
                                            barColor = Color(0xFFDDD6FE),
                                            barCount = 6,
                                            modifier = Modifier.size(width = 26.dp, height = 13.dp)
                                        )
                                        Text("${vid.soundTitle} · ${Lot1Catalog.formatCompactNumber(vid.soundUses.toLong())} vidéos", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }

            "create" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("Publier un extrait AllTok", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                BasicTextField(
                                    value = draftCaption,
                                    onValueChange = { draftCaption = it },
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(accent),
                                    decorationBox = { inner ->
                                        if (draftCaption.isEmpty()) Text("Décris ta vidéo (teaser, studio, choré)…", color = p.textMuted, fontSize = 12.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                BasicTextField(
                                    value = draftTag,
                                    onValueChange = { draftTag = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accent)
                                    .clickable {
                                        val title = gameState.songs.firstOrNull()?.title ?: "Original Sound"
                                        onPublishVideo(draftCaption.ifBlank { "Nouvel extrait en exclu !" }, title, draftTag)
                                        draftCaption = ""
                                        activeTab = "feed"
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Publier le clip", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    Text("Lancer un challenge viral sur un single", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    if (gameState.songs.isEmpty()) {
                        Text("Enregistre un single au Studio pour lancer un challenge viral.", color = p.textMuted, fontSize = 12.sp)
                    } else {
                        gameState.songs.take(8).forEach { s ->
                            LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Score viral : ${s.viralScore}/100", color = accent, fontSize = 11.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(accent)
                                            .clickable {
                                                onLaunchChallenge(s.id)
                                                activeTab = "feed"
                                            }
                                            .padding(horizontal = 13.dp, vertical = 7.dp)
                                    ) {
                                        Text("Lancer", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("Challenges", "${gameState.viralChallengesCount}", accent, Modifier.weight(1f))
                        MetricPill("Fans", Lot1Catalog.formatCompactNumber(gameState.artist.fans), p.accentSky, Modifier.weight(1f))
                    }
                    Text("Tes clips publiés", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    val mine = gameState.allTokVideos.filter { it.isPlayer }
                    if (mine.isEmpty()) {
                        StarzEmptyState("film", "Pas encore de vidéo", "Publie ton premier clip depuis l'onglet Créer.", accent)
                    } else {
                        mine.forEach { v ->
                            LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                                Column {
                                    Text(v.caption, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${v.hashtag} · ${v.likes} likes · Son : ${v.soundTitle}", color = p.textMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
