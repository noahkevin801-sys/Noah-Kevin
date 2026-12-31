package com.allstarz.app.ui.apps

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * 100% TikTok-faithful AllTok App:
 * - Edge-to-edge full-screen vertical 9:16 VerticalPager above pure black TikTok bottom bar
 * - Transparent top overlay tabs ("Suivis" | "Pour toi") with white underline + search toggle
 * - Right lateral rail: Avatar + pink "+" follow badge, Heart, Comments, Bookmark, Share, Spinning Vinyl
 * - Bottom-left overlaid metadata: @handle, caption, #hashtags, #AllTokChallenge & equalizer sound strip
 * - Authentic TikTok tricolor "+" create button in bottom bar & 3-column profile video grid.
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
    onToggleFollow: (handle: String) -> Unit,
    onAddComment: (postId: String, text: String) -> Unit = { _, _ -> },
    onToggleBookmark: (String) -> Unit = {}
) {
    val bgBlack = Color(0xFF000000)
    val surfaceDark = Color(0xFF161823)
    val tikPink = Color(0xFFFE2C55)
    val tikCyan = Color(0xFF25F4EE)
    val tikGold = Color(0xFFFACE15)

    var activeTab by remember { mutableStateOf("feed") } // "feed" | "create" | "profile"
    var feedMode by remember { mutableStateOf("Pour toi") } // "Suivis" | "Pour toi"
    var subCategory by remember { mutableStateOf("Tous") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var paused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var commentsVideoId by remember { mutableStateOf<String?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var sharedHint by remember { mutableStateOf<String?>(null) }
    var draftCaption by remember { mutableStateOf("") }
    var draftTag by remember { mutableStateOf("#AllTokChallenge") }

    val inf = rememberInfiniteTransition(label = "alltok_vinyl")
    val vinylAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "vinyl_spin"
    )

    val videos = remember(gameState.allTokVideos, feedMode, subCategory, searchQuery, gameState.followedHandles) {
        val base = when (feedMode) {
            "Suivis" -> gameState.allTokVideos.filter { it.authorHandle in gameState.followedHandles || it.isPlayer }
                .ifEmpty { gameState.allTokVideos }
            else -> gameState.allTokVideos
        }
        val byCat = if (subCategory == "Tous") base else base.filter { it.category.equals(subCategory, true) }.ifEmpty { base }
        if (searchQuery.isBlank()) byCat
        else byCat.filter {
            it.caption.contains(searchQuery, true) ||
                it.soundTitle.contains(searchQuery, true) ||
                it.authorHandle.contains(searchQuery, true) ||
                it.hashtag.contains(searchQuery, true)
        }
    }

    val playerHandle = "@${gameState.artist.stageName.lowercase().replace(" ", "")}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBlack)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Main Viewport above Bottom Bar
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                "feed" -> {
                    if (videos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bgBlack)
                                .statusBarsPadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                StarzIcon("play", tikPink, size = 34.dp)
                                Text("Aucun clip AllTok trouvé", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Crée ton premier extrait viral ou réinitialise le filtre.",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 12.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(tikPink)
                                        .clickable {
                                            searchQuery = ""
                                            subCategory = "Tous"
                                            activeTab = "create"
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Créer un clip", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val pagerState = rememberPagerState(pageCount = { videos.size })
                        VerticalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { idx ->
                            val vid = videos[idx]
                            val liked = vid.id in gameState.likedPostIds
                            val saved = vid.id in gameState.bookmarkedPostIds
                            val followed = vid.authorHandle in gameState.followedHandles

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(bgBlack)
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
                                    heightPx = 960,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Top & Bottom cinematic contrast scrim
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Black.copy(alpha = 0.52f),
                                                    0.22f to Color.Transparent,
                                                    0.58f to Color.Transparent,
                                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                                )
                                            )
                                        )
                                )

                                // Pause icon in center
                                if (paused) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .align(Alignment.Center),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon("play", Color.White.copy(alpha = 0.92f), size = 30.dp)
                                    }
                                }

                                // Right vertical TikTok action rail
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 10.dp, bottom = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Creator Avatar + pink "+" follow badge
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clickable {
                                                if (!vid.isPlayer) onToggleFollow(vid.authorHandle) else activeTab = "profile"
                                            },
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, Color.White, CircleShape)
                                        ) {
                                            StarzGeneratedAvatar(vid.authorHandle, vid.authorName, accentHex = vid.accentHex, sizeDp = 46.dp)
                                        }
                                        if (!vid.isPlayer && !followed) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .size(19.dp)
                                                    .clip(CircleShape)
                                                    .background(tikPink),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                StarzIcon("plus", Color.White, size = 11.dp, strokeWidthDp = 2.8f)
                                            }
                                        } else if (!vid.isPlayer && followed) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                StarzIcon("check", tikPink, size = 10.dp, strokeWidthDp = 2.8f)
                                            }
                                        }
                                    }

                                    // Heart (Likes)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.clickable { onToggleLikeVideo(vid.id) }
                                    ) {
                                        StarzIcon(
                                            if (liked) "heart_fill" else "heart",
                                            if (liked) tikPink else Color.White,
                                            size = 30.dp,
                                            strokeWidthDp = 2f
                                        )
                                        Text(
                                            Lot1Catalog.formatCompactNumber(vid.likes.toLong()),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Comments
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.clickable { commentsVideoId = vid.id }
                                    ) {
                                        StarzIcon("chat", Color.White, size = 28.dp, strokeWidthDp = 2f)
                                        Text(
                                            Lot1Catalog.formatCompactNumber(vid.comments.toLong()),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Bookmark (Favorites)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.clickable { onToggleBookmark(vid.id) }
                                    ) {
                                        StarzIcon(
                                            if (saved) "bookmark_fill" else "bookmark",
                                            if (saved) tikGold else Color.White,
                                            size = 27.dp,
                                            strokeWidthDp = 2f
                                        )
                                        Text(
                                            if (saved) "Enregistré" else "Favori",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Share
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.clickable { sharedHint = vid.soundTitle }
                                    ) {
                                        StarzIcon("share", Color.White, size = 26.dp, strokeWidthDp = 2f)
                                        Text(
                                            Lot1Catalog.formatCompactNumber(vid.shares.toLong()),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Rotating Vinyl Disc
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .rotate(if (!paused && !isMuted) vinylAngle else 0f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(Color(0xFF1A1A1D))
                                            drawCircle(Color(0xFF3F3F46), radius = size.minDimension * 0.44f, style = Stroke(3f))
                                            drawCircle(Color.White.copy(alpha = 0.2f), radius = size.minDimension * 0.34f, style = Stroke(1.5f))
                                            drawCircle(tikPink, radius = size.minDimension * 0.19f)
                                            drawCircle(Color.Black, radius = size.minDimension * 0.06f, center = Offset(size.width / 2f, size.height / 2f))
                                        }
                                    }
                                }

                                // Bottom-left TikTok metadata + marquee sound strip
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.76f)
                                        .padding(start = 12.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            vid.authorHandle,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (vid.verified) {
                                            StarzVerifiedBadge(tint = tikCyan, sizeDp = 14)
                                        }
                                        if (!vid.isPlayer && !followed) {
                                            Text(
                                                "• Suivre",
                                                color = tikPink,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { onToggleFollow(vid.authorHandle) }
                                            )
                                        }
                                    }
                                    Text(
                                        vid.caption,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            vid.hashtag,
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(tikPink.copy(alpha = 0.85f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("#AllTokChallenge", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        StarzIcon("music", Color.White, size = 13.dp)
                                        StarzAnimatedEqualizer(
                                            isPlaying = !paused && !isMuted,
                                            barColor = Color.White,
                                            barCount = 5,
                                            modifier = Modifier.size(width = 20.dp, height = 11.dp)
                                        )
                                        Text(
                                            "Son original — ${vid.soundTitle} (${Lot1Catalog.formatCompactNumber(vid.soundUses.toLong())} vidéos)",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Transparent Floating TikTok Top Header Overlay ("Suivis" | "Pour toi" + Search + Mute + Back)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .clickable(onClick = onBack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon("back", Color.White, size = 18.dp, strokeWidthDp = 2.2f)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .clickable { isMuted = !isMuted },
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarzIcon(if (isMuted) "volume_off" else "volume_on", Color.White, size = 16.dp)
                                }
                            }

                            // Center "Suivis | Pour toi" TikTok tabs
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("Suivis", "Pour toi").forEach { mode ->
                                    val selected = feedMode == mode
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { feedMode = mode }
                                    ) {
                                        Text(
                                            text = mode,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(26.dp)
                                                .height(2.5.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (selected) Color.White else Color.Transparent)
                                        )
                                    }
                                }
                            }

                            // Top-right Search magnifying glass
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .clickable { searchOpen = !searchOpen },
                                contentAlignment = Alignment.Center
                            ) {
                                StarzIcon("search", Color.White, size = 18.dp, strokeWidthDp = 2.2f)
                            }
                        }

                        if (searchOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.78f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF27272A))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StarzIcon("search", Color(0xFF9CA3AF), size = 15.dp)
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                        cursorBrush = SolidColor(tikPink),
                                        decorationBox = { inner ->
                                            if (searchQuery.isEmpty()) Text("Rechercher un son, hashtag, artiste…", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                                            inner()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        StarzIcon("close", Color(0xFF9CA3AF), size = 14.dp, modifier = Modifier.clickable { searchQuery = "" })
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Tous", "Tendances", "Musique", "Artistes").forEach { cat ->
                                        val sel = subCategory == cat
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (sel) tikPink else Color(0xFF27272A))
                                                .clickable { subCategory = cat }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(cat, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Shared quick toast
                    if (sharedHint != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 56.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF1F2937).copy(alpha = 0.94f))
                                .clickable { sharedHint = null }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text("Lien « $sharedHint » copié !", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Comments Bottom Sheet Drawer
                    val cVid = videos.firstOrNull { it.id == commentsVideoId }
                    if (cVid != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable { commentsVideoId = null },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                    .background(Color(0xFF18181B))
                                    .clickable {}
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${cVid.comments} commentaires",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StarzIcon(
                                        "close",
                                        Color(0xFF9CA3AF),
                                        size = 18.dp,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .clickable { commentsVideoId = null }
                                    )
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF27272A)))

                                if (cVid.commentItems.isEmpty()) {
                                    Text(
                                        "Sois le premier à commenter !",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.padding(vertical = 18.dp)
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .height(190.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        cVid.commentItems.forEach { cm ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                StarzGeneratedAvatar(cm.authorName, cm.authorName, accentHex = "#FE2C55", sizeDp = 30.dp)
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        cm.authorName,
                                                        color = Color(0xFFA1A1AA),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(cm.text, color = Color.White, fontSize = 13.sp)
                                                    Text(cm.timeLabel, color = Color(0xFF71717A), fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0xFF27272A))
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        BasicTextField(
                                            value = commentDraft,
                                            onValueChange = { commentDraft = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                            cursorBrush = SolidColor(tikPink),
                                            decorationBox = { inner ->
                                                if (commentDraft.isEmpty()) Text("Ajouter un commentaire…", color = Color(0xFF71717A), fontSize = 12.5.sp)
                                                inner()
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(tikPink)
                                            .clickable {
                                                if (commentDraft.isNotBlank()) {
                                                    onAddComment(cVid.id, commentDraft.trim())
                                                    commentDraft = ""
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon("send", Color.White, size = 16.dp)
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
                            .background(bgBlack)
                            .statusBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable { activeTab = "feed" })
                            Text("Publier sur AllTok", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(surfaceDark)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Description du clip", color = Color(0xFFA1A1AA), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF09090B))
                                    .padding(12.dp)
                            ) {
                                BasicTextField(
                                    value = draftCaption,
                                    onValueChange = { draftCaption = it },
                                    textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                                    cursorBrush = SolidColor(tikPink),
                                    decorationBox = { inner ->
                                        if (draftCaption.isEmpty()) Text("Décris ta vidéo (teaser, studio, choré)…", color = Color(0xFF71717A), fontSize = 12.5.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text("Hashtag", color = Color(0xFFA1A1AA), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF09090B))
                                    .padding(12.dp)
                            ) {
                                BasicTextField(
                                    value = draftTag,
                                    onValueChange = { draftTag = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = tikCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(tikPink),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tikPink)
                                    .clickable {
                                        val title = gameState.songs.firstOrNull()?.title ?: "Original Sound"
                                        onPublishVideo(draftCaption.ifBlank { "Nouvel extrait en exclu !" }, title, draftTag)
                                        draftCaption = ""
                                        activeTab = "feed"
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Publier", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text("Lancer un #AllTokChallenge", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        if (gameState.songs.isEmpty()) {
                            Text("Enregistre un single au Studio pour lancer un challenge viral.", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                        } else {
                            gameState.songs.take(8).forEach { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(surfaceDark)
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Text("Score viral : ${s.viralScore}/100", color = tikCyan, fontSize = 11.5.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(tikPink)
                                            .clickable {
                                                onLaunchChallenge(s.id)
                                                activeTab = "feed"
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text("Lancer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Authentic TikTok Dark Profile
                    val mine = gameState.allTokVideos.filter { it.isPlayer }
                    val totalLikes = mine.sumOf { it.likes.toLong() } + gameState.artist.fans
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgBlack)
                            .statusBarsPadding()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StarzIcon("back", Color.White, size = 20.dp, modifier = Modifier.clickable(onClick = onBack))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(gameState.artist.stageName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                StarzVerifiedBadge(tint = tikCyan, sizeDp = 14)
                            }
                            StarzIcon("more_horiz", Color.White, size = 20.dp)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF1F1F23)))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StarzGeneratedAvatar(
                                seed = gameState.playerId,
                                name = gameState.artist.stageName,
                                accentHex = gameState.avatar3d.neonAccentHex,
                                sizeDp = 88.dp
                            )
                            Text(playerHandle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                            // Centered 3 TikTok stats: Suivis | Abonnés | J'aime
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(26.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${gameState.followedHandles.size}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("Suivis", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(Lot1Catalog.formatCompactNumber(gameState.artist.fans), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("Abonnés", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(Lot1Catalog.formatCompactNumber(totalLikes), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("J'aime", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF27272A))
                                        .clickable { activeTab = "create" }
                                        .padding(horizontal = 20.dp, vertical = 9.dp)
                                ) {
                                    Text("Créer un clip", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF27272A))
                                        .clickable { sharedHint = playerHandle }
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text("Partager", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Text(
                                "${gameState.viralChallengesCount} challenge(s) #AllTokChallenge · ${gameState.socialBio}",
                                color = Color(0xFFD4D4D8),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Grid / Bookmark tab bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, Color(0xFF1F1F23))
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StarzIcon("grid", Color.White, size = 19.dp)
                            StarzIcon("bookmark", Color(0xFF71717A), size = 19.dp)
                            StarzIcon("heart", Color(0xFF71717A), size = 19.dp)
                        }

                        if (mine.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StarzIcon("film", Color(0xFF71717A), size = 28.dp)
                                Text("Aucune vidéo publiée", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Appuie sur + pour lancer ton premier extrait.", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                            }
                        } else {
                            // 3-column TikTok 9:16 video grid
                            mine.chunked(3).forEach { rowVideos ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                                ) {
                                    for (col in 0 until 3) {
                                        val v = rowVideos.getOrNull(col)
                                        if (v != null) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.75f)
                                                    .clickable { activeTab = "feed" }
                                            ) {
                                                StarzGeneratedArtwork(
                                                    seed = "prof_tok_${v.id}",
                                                    title = v.soundTitle,
                                                    kind = ArtworkKind.BACKSTAGE,
                                                    accentHex = v.accentHex,
                                                    secondaryHex = v.secondaryHex,
                                                    widthPx = 220,
                                                    heightPx = 300,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    StarzIcon("play", Color.White, size = 11.dp)
                                                    Text(
                                                        Lot1Catalog.formatCompactNumber(v.likes.toLong()),
                                                        color = Color.White,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(1.5.dp))
                            }
                        }
                    }
                }
            }
        }

        // Authentic TikTok Bottom Navigation Bar (#000000 with signature Cyan/White/Pink "+" button)
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF1F1F23)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBlack)
                .padding(vertical = 8.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "feed"; commentsVideoId = null }
            ) {
                StarzIcon("home", if (activeTab == "feed") Color.White else Color(0xFF9CA3AF), size = 21.dp)
                Text(
                    "Accueil",
                    color = if (activeTab == "feed") Color.White else Color(0xFF9CA3AF),
                    fontSize = 10.sp,
                    fontWeight = if (activeTab == "feed") FontWeight.Bold else FontWeight.Medium
                )
            }

            // Iconic TikTok tricolor "+" button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "create"; commentsVideoId = null },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(width = 48.dp, height = 28.dp)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(width = 40.dp, height = 28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tikCyan)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 40.dp, height = 28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tikPink)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(width = 40.dp, height = 28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        StarzIcon("plus", Color.Black, size = 16.dp, strokeWidthDp = 2.6f)
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = "profile"; commentsVideoId = null }
            ) {
                StarzIcon("user", if (activeTab == "profile") Color.White else Color(0xFF9CA3AF), size = 21.dp)
                Text(
                    "Profil",
                    color = if (activeTab == "profile") Color.White else Color(0xFF9CA3AF),
                    fontSize = 10.sp,
                    fontWeight = if (activeTab == "profile") FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
