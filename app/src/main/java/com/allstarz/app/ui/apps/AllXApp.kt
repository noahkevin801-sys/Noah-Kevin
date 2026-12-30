package com.allstarz.app.ui.apps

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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzAnimatedEqualizer
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.graphics.StarzGeneratedAvatar
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllX (X / Twitter-like) App:
 * Accueil (posts, likes, reposts, replies, composer) | Tendances | Recherche | Profil.
 */
@Composable
fun AllXApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPublishPost: (platform: String, text: String, hashtag: String) -> Unit,
    onToggleLikePost: (String) -> Unit,
    onToggleRepost: (String) -> Unit,
    onAddComment: (postId: String, text: String) -> Unit,
    onToggleFollow: (handle: String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF0EA5E9)
    var activeTab by remember { mutableStateOf("home") }
    var draft by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("#${gameState.artist.stageName.replace(" ", "")}") }
    var search by remember { mutableStateOf("") }
    var replyingToId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    val posts = gameState.socialPosts.filter { it.platform == "allx" }
    val trendTags = remember(posts) {
        posts.mapNotNull { it.hashtag.takeIf { h -> h.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    val tabs = listOf(
        AppTabItem("home", "Accueil", "home"),
        AppTabItem("trends", "Tendances", "trending"),
        AppTabItem("search", "Recherche", "search"),
        AppTabItem("profile", "Profil", "user")
    )

    StarzAppChrome(
        title = "AllX",
        subtitle = "Fil d'actualités & tendances en temps réel",
        accentColor = accent,
        isOnline = isOnline,
        onBack = onBack,
        tabs = tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                "home" -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(10.dp)) {
                                BasicTextField(
                                    value = draft,
                                    onValueChange = { if (it.length <= 280) draft = it },
                                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(accent),
                                    decorationBox = { inner ->
                                        if (draft.isEmpty()) Text("Quoi de neuf sur la scène musicale ?", color = p.textMuted, fontSize = 12.5.sp)
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tag, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("${draft.length}/280", color = p.textMuted, fontSize = 10.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(accent)
                                        .clickable {
                                            if (draft.isNotBlank()) {
                                                onPublishPost("allx", draft.trim(), tag)
                                                draft = ""
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Poster", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    posts.forEach { post ->
                        val liked = post.id in gameState.likedPostIds
                        val reposted = post.id in gameState.repostedPostIds
                        val followed = post.authorHandle in gameState.followedHandles
                        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StarzGeneratedAvatar(post.authorHandle, post.authorName, accentHex = post.accentHex, sizeDp = 36.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(post.authorName + if (post.verified) " ✓" else "", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(post.authorHandle, color = p.textMuted, fontSize = 10.5.sp)
                                    }
                                    if (!post.isPlayer) {
                                        Text(
                                            if (followed) "Suivi" else "Suivre",
                                            color = if (followed) p.textMuted else accent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.clickable { onToggleFollow(post.authorHandle) }
                                        )
                                    }
                                }
                                Text(post.text, color = p.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                                if (post.hashtag.isNotBlank()) Text(post.hashtag, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
                                            .height(108.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    ) {
                                        StarzGeneratedArtwork(
                                            seed = "allx_${post.id}_${post.authorName}",
                                            title = post.mediaLabel.ifBlank { post.hashtag.ifBlank { post.authorName } },
                                            subtitle = "Audio / Actu",
                                            kind = ArtworkKind.THUMBNAIL,
                                            accentHex = post.accentHex,
                                            widthPx = 480,
                                            heightPx = 220,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.Black.copy(alpha = 0.56f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            StarzAnimatedEqualizer(
                                                isPlaying = true,
                                                barColor = accent,
                                                barCount = 6,
                                                modifier = Modifier.size(width = 28.dp, height = 12.dp)
                                            )
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { replyingToId = if (replyingToId == post.id) null else post.id }) {
                                        StarzIcon("chat", p.textMuted, size = 15.dp)
                                        Text("${post.comments}", color = p.textMuted, fontSize = 11.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onToggleRepost(post.id) }) {
                                        StarzIcon("repeat", if (reposted) p.accentEmerald else p.textMuted, size = 15.dp)
                                        Text("${post.reposts}", color = if (reposted) p.accentEmerald else p.textMuted, fontSize = 11.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onToggleLikePost(post.id) }) {
                                        StarzIcon(if (liked) "heart_fill" else "heart", if (liked) p.accentRose else p.textMuted, size = 15.dp)
                                        Text("${post.likes}", color = if (liked) p.accentRose else p.textMuted, fontSize = 11.sp)
                                    }
                                }
                                if (replyingToId == post.id) {
                                    post.commentItems.take(3).forEach { cm ->
                                        Text("↳ ${cm.authorName}: ${cm.text}", color = p.textMuted, fontSize = 11.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)) {
                                            BasicTextField(
                                                value = replyText,
                                                onValueChange = { replyText = it },
                                                singleLine = true,
                                                textStyle = TextStyle(color = p.textPrimary, fontSize = 12.sp),
                                                cursorBrush = SolidColor(accent),
                                                decorationBox = { inner ->
                                                    if (replyText.isEmpty()) Text("Répondre…", color = p.textMuted, fontSize = 11.5.sp)
                                                    inner()
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Text(
                                            "Envoyer",
                                            color = accent,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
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
                }

                "trends" -> {
                    Text("Tendances AllX", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    val activeDrama = gameState.dramaEngine.activeMajor
                    if (activeDrama != null) {
                        LiquidGlassCard(cornerRadius = 18.dp, highlighted = true, contentPadding = PaddingValues(13.dp)) {
                            Column {
                                Text("DRAMA TENDANCE #1", color = p.accentRose, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                Text(activeDrama.hashtag, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Buzz ${activeDrama.buzzMeter}/100 · ${activeDrama.title}", color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }
                    trendTags.forEachIndexed { idx, entry ->
                        LiquidGlassSubtleCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            onClick = { search = entry.key; activeTab = "search" },
                            contentPadding = PaddingValues(13.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("#${idx + 1} · Musique", color = p.textMuted, fontSize = 10.sp)
                                    Text(entry.key, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text("${entry.value * 420} posts", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "search" -> {
                    AppSearchField(search, { search = it }, "Rechercher posts, artistes, #tags…")
                    val hits = posts.filter { search.isBlank() || it.text.contains(search, true) || it.hashtag.contains(search, true) || it.authorName.contains(search, true) }
                    if (hits.isEmpty()) StarzEmptyState("search", "Aucun résultat", "Essaye un autre mot-clé ou hashtag.", accent)
                    hits.forEach { post ->
                        LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(12.dp)) {
                            Column {
                                Text("${post.authorName} ${post.authorHandle}", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(post.text, color = p.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                else -> {
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#0EA5E9", sizeDp = 52.dp)
                                Column {
                                    Text(gameState.artist.stageName, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("@${gameState.artist.stageName.lowercase().replace(" ", "")}", color = accent, fontSize = 12.sp)
                                }
                            }
                            Text(gameState.socialBio, color = p.textSecondary, fontSize = 12.5.sp)
                            Text("${Lot1Catalog.formatCompactNumber(gameState.artist.fans)} abonnés · ${gameState.artist.playerPostCount} posts", color = p.textMuted, fontSize = 11.sp)
                        }
                    }
                    posts.filter { it.isPlayer }.forEach { post ->
                        LiquidGlassSubtleCard(cornerRadius = 15.dp, contentPadding = PaddingValues(12.dp)) {
                            Text(post.text, color = p.textPrimary, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
}
