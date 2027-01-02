package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

/**
 * 100% Native X (Twitter)-inspired AllX UI:
 * - Top header with Back arrow, centered "𝕏" emblem, and "Souscrire / Vérifié" badge
 * - "Pour vous" and "Abonnements" top tabs with #1D9BF0 blue indicator bar
 * - Continuous timeline separated by thin hairlines (no boxed cards)
 * - Row layout: Avatar left, Name + Blue Verified + @handle + time single line, post text + rounded media + 4 action icons
 * - Blue floating "+" button at bottom right to compose a post
 */
@Composable
fun AllXApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPublishPost: (platform: String, text: String, hashtag: String) -> Unit,
    onToggleLikePost: (String) -> Unit,
    onToggleRepost: (String) -> Unit,
    onToggleBookmarkPost: (String) -> Unit = {},
    onAddComment: (postId: String, text: String) -> Unit,
    onToggleFollow: (handle: String) -> Unit,
    onToggleSubscribe: () -> Unit = {}
) {
    val p = LocalStarzPalette.current
    val xBg = Color(0xFF000000)
    val xHairline = Color(0xFF2F3336)
    val xBlue = Color(0xFF1D9BF0)
    val xMuted = Color(0xFF71767B)
    val xPink = Color(0xFFF91880)
    val xGreen = Color(0xFF00BA7C)

    var activeTab by remember { mutableStateOf("home") } // home | search | trends | profile
    var feedSubTab by remember { mutableStateOf("Pour vous") } // Pour vous | Abonnements
    var playingPostId by remember { mutableStateOf<String?>(null) }
    var composerOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("#${gameState.artist.stageName.replace(" ", "")}") }
    var search by remember { mutableStateOf("") }
    var replyingToId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }
    var sharedHint by remember { mutableStateOf<String?>(null) }

    val posts = gameState.socialPosts.filter { it.platform == "allx" }
    val filteredPosts = remember(posts, feedSubTab, gameState.followedHandles) {
        when (feedSubTab) {
            "Abonnements" -> posts.filter { it.authorHandle in gameState.followedHandles || it.isPlayer }
            else -> posts
        }
    }
    val trendTags = remember(posts) {
        posts.mapNotNull { it.hashtag.takeIf { h -> h.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(xBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Authentic X Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StarzIcon("back", Color.White, size = 19.dp, strokeWidthDp = 2.2f, modifier = Modifier.clickable { onBack() })
                Box(modifier = Modifier.clickable { activeTab = "profile" }) {
                    StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#1D9BF0", sizeDp = 28.dp)
                }
            }
            Text("𝕏", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (gameState.allxVerified) Color(0xFF16181C) else Color.White)
                    .border(1.dp, if (gameState.allxVerified) xHairline else Color.White, RoundedCornerShape(999.dp))
                    .clickable { onToggleSubscribe() }
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (gameState.allxVerified) {
                    StarzVerifiedBadge(tint = xBlue, sizeDp = 12)
                }
                Text(
                    if (gameState.allxVerified) "Vérifié" else "Souscrire",
                    color = if (gameState.allxVerified) Color.White else Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Top Tabs for Home Feed ("Pour vous" | "Abonnements") with Blue Indicator Bar
        if (activeTab == "home") {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Pour vous", "Abonnements").forEach { sub ->
                    val sel = feedSubTab == sub
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { feedSubTab = sub },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = sub,
                            color = if (sel) Color.White else xMuted,
                            fontSize = 13.5.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) xBlue else Color.Transparent)
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline))
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                when (activeTab) {
                    "home" -> {
                        if (filteredPosts.isEmpty()) {
                            StarzEmptyState("megaphone", "Aucun post ici", "Appuie sur + en bas à droite pour publier sur AllX.", xBlue)
                        } else {
                            filteredPosts.forEachIndexed { idx, post ->
                                val liked = post.id in gameState.likedPostIds
                                val reposted = post.id in gameState.repostedPostIds
                                val saved = post.id in gameState.bookmarkedPostIds
                                val followed = post.authorHandle in gameState.followedHandles
                                val isPlayingHere = playingPostId == post.id
                                val viewCount = if (post.views > 0) post.views else maxOf(180, post.likes * 14)
                                val timeAgo = "${(idx % 9) + 1}h"

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    StarzGeneratedAvatar(post.authorHandle, post.authorName, accentHex = post.accentHex, sizeDp = 42.dp)

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        // Single-line Header: Name + Verified + @handle · time + Suivre
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = post.authorName,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (post.verified || (post.isPlayer && gameState.allxVerified)) {
                                                StarzVerifiedBadge(tint = xBlue, sizeDp = 13)
                                            }
                                            Text(
                                                text = "${post.authorHandle} · $timeAgo",
                                                color = xMuted,
                                                fontSize = 12.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!post.isPlayer && !followed) {
                                                Text(
                                                    "Suivre",
                                                    color = xBlue,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.clickable { onToggleFollow(post.authorHandle) }
                                                )
                                            }
                                        }

                                        // Post Text + Hashtag
                                        Text(
                                            text = post.text + if (post.hashtag.isNotBlank()) " ${post.hashtag}" else "",
                                            color = Color(0xFFE7E9EA),
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp
                                        )

                                        // Integrated Rounded Media
                                        val hasMusicMedia = post.mediaLabel.isNotBlank() ||
                                            post.text.contains("single", true) ||
                                            post.text.contains("album", true) ||
                                            post.text.contains("clip", true) ||
                                            post.text.contains("sortie", true) ||
                                            post.hashtag.contains("new", true)
                                        if (hasMusicMedia) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(145.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .border(0.7.dp, xHairline, RoundedCornerShape(14.dp))
                                            ) {
                                                StarzGeneratedArtwork(
                                                    seed = "allx_${post.id}_${post.authorName}",
                                                    title = post.mediaLabel.ifBlank { post.hashtag.ifBlank { post.authorName } },
                                                    subtitle = "Audio / Actu",
                                                    kind = ArtworkKind.THUMBNAIL,
                                                    accentHex = post.accentHex,
                                                    widthPx = 540,
                                                    heightPx = 280,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(9.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(if (isPlayingHere) xBlue else Color.Black.copy(alpha = 0.7f))
                                                        .clickable { playingPostId = if (isPlayingHere) null else post.id }
                                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    StarzAnimatedEqualizer(
                                                        isPlaying = isPlayingHere,
                                                        barColor = Color.White,
                                                        barCount = 4,
                                                        modifier = Modifier.size(width = 18.dp, height = 11.dp)
                                                    )
                                                    Text(if (isPlayingHere) "Pause" else "Écouter", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        // 4 Action Icons Aligned Under Text: Répondre, Reposter, J'aime, Vues/Partager
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable { replyingToId = if (replyingToId == post.id) null else post.id }
                                            ) {
                                                StarzIcon("chat", xMuted, size = 15.dp)
                                                Text("${post.comments}", color = xMuted, fontSize = 11.5.sp)
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable { onToggleRepost(post.id) }
                                            ) {
                                                StarzIcon("repeat", if (reposted) xGreen else xMuted, size = 15.dp)
                                                Text("${post.reposts}", color = if (reposted) xGreen else xMuted, fontSize = 11.5.sp)
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable { onToggleLikePost(post.id) }
                                            ) {
                                                StarzIcon(if (liked) "heart_fill" else "heart", if (liked) xPink else xMuted, size = 15.dp)
                                                Text("${post.likes}", color = if (liked) xPink else xMuted, fontSize = 11.5.sp)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    StarzIcon("bar", xMuted, size = 14.dp)
                                                    Text(Lot1Catalog.formatCompactNumber(viewCount.toLong()), color = xMuted, fontSize = 11.5.sp)
                                                }
                                                StarzIcon(
                                                    if (saved) "bookmark_fill" else "share",
                                                    if (saved) xBlue else xMuted,
                                                    size = 14.dp,
                                                    modifier = Modifier.clickable {
                                                        onToggleBookmarkPost(post.id)
                                                        sharedHint = "Post enregistré & lien copié"
                                                    }
                                                )
                                            }
                                        }

                                        if (replyingToId == post.id) {
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 4.dp)) {
                                                post.commentItems.take(3).forEach { cm ->
                                                    Text("↳ ${cm.authorName}: ${cm.text}", color = xMuted, fontSize = 11.5.sp)
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(Color(0xFF16181C))
                                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    BasicTextField(
                                                        value = replyText,
                                                        onValueChange = { replyText = it },
                                                        singleLine = true,
                                                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                                        cursorBrush = SolidColor(xBlue),
                                                        decorationBox = { inner ->
                                                            if (replyText.isEmpty()) Text("Poster votre réponse", color = xMuted, fontSize = 12.sp)
                                                            inner()
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        "Répondre",
                                                        color = xBlue,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.clickable {
                                                            if (replyText.isNotBlank()) {
                                                                onAddComment(post.id, replyText.trim())
                                                                replyText = ""
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline))
                            }
                        }
                        Spacer(modifier = Modifier.height(74.dp))
                    }

                    "search" -> {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppSearchField(search, { search = it }, "Rechercher sur X…")
                            val hits = posts.filter {
                                search.isBlank() || it.text.contains(search, true) || it.hashtag.contains(search, true) || it.authorName.contains(search, true)
                            }
                            if (hits.isEmpty()) StarzEmptyState("search", "Aucun résultat", "Essaye un autre mot-clé ou hashtag.", xBlue)
                            hits.forEach { post ->
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${post.authorName} ${post.authorHandle}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(post.text, color = Color(0xFFD9D9D9), fontSize = 13.sp)
                                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline).padding(top = 6.dp))
                                }
                            }
                        }
                    }

                    "trends" -> {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Tendances pour vous", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            val activeDrama = gameState.dramaEngine.activeMajor
                            if (activeDrama != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF16181C))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("1 · Musique · Tendance", color = xMuted, fontSize = 11.sp)
                                    Text(activeDrama.hashtag, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${activeDrama.buzzMeter * 450} publications · ${activeDrama.title}", color = xMuted, fontSize = 12.sp)
                                }
                            }
                            trendTags.forEachIndexed { idx, entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { search = entry.key; activeTab = "search" }
                                        .padding(vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("${idx + 2} · Musique · Tendance", color = xMuted, fontSize = 11.sp)
                                    Text(entry.key, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text("${entry.value * 420} posts", color = xMuted, fontSize = 11.5.sp)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline))
                            }
                        }
                    }

                    else -> {
                        // X Profile Banner & Header
                        Box(modifier = Modifier.fillMaxWidth().height(104.dp).background(Color(0xFF16202A)))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#1D9BF0", sizeDp = 64.dp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(gameState.artist.stageName, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                                if (gameState.allxVerified) StarzVerifiedBadge(tint = xBlue, sizeDp = 16)
                            }
                            Text("@${gameState.artist.stageName.lowercase().replace(" ", "")}", color = xMuted, fontSize = 13.sp)
                            Text(gameState.socialBio, color = Color.White, fontSize = 13.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                val xSubs = maxOf(gameState.artist.subscribers, gameState.artist.onlineFollowerCount)
                                Text("${gameState.followedHandles.size} abonnements", color = xMuted, fontSize = 12.5.sp)
                                Text("${Lot1Catalog.formatCompactNumber(xSubs)} abonnés", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline))
                        posts.filter { it.isPlayer }.forEach { post ->
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(post.text, color = Color.White, fontSize = 14.sp)
                                if (post.hashtag.isNotBlank()) Text(post.hashtag, color = xBlue, fontSize = 12.5.sp)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline))
                        }
                    }
                }
            }

            // Blue Floating "+" Action Button at Bottom Right
            if (activeTab == "home" && !composerOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(xBlue)
                        .clickable { composerOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("plus", Color.White, size = 24.dp, strokeWidthDp = 2.6f)
                }
            }

            if (sharedHint != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(xBlue)
                        .clickable { sharedHint = null }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(sharedHint!!, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Post Composer Modal Overlay
            if (composerOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .clickable { composerOpen = false }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().clickable {},
                        cornerRadius = 20.dp,
                        highlighted = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Annuler", color = xMuted, fontSize = 13.sp, modifier = Modifier.clickable { composerOpen = false })
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(xBlue)
                                        .clickable {
                                            if (draft.isNotBlank()) {
                                                onPublishPost("allx", draft.trim(), tag)
                                                draft = ""
                                                composerOpen = false
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 7.dp)
                                ) {
                                    Text("Poster", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { if (it.length <= 280) draft = it },
                                textStyle = TextStyle(color = p.textPrimary, fontSize = 15.sp),
                                cursorBrush = SolidColor(xBlue),
                                decorationBox = { inner ->
                                    if (draft.isEmpty()) Text("Quoi de neuf ?", color = xMuted, fontSize = 15.sp)
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth().height(92.dp)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                BasicTextField(
                                    value = tag,
                                    onValueChange = { tag = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = xBlue, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(xBlue),
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${draft.length}/280", color = xMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Authentic Bottom X Navigation Bar
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(xHairline))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(xBg)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "home" to "home",
                "search" to "search",
                "trends" to "trending",
                "profile" to "user"
            ).forEach { (id, icon) ->
                val sel = activeTab == id
                Box(
                    modifier = Modifier.weight(1f).clickable { activeTab = id },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon(icon, if (sel) Color.White else xMuted, size = 22.dp, strokeWidthDp = if (sel) 2.4f else 1.8f)
                }
            }
        }
    }
}
