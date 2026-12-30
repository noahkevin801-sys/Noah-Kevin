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
import com.allstarz.app.core.model.AllGramStoryRecord
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllGram (Instagram-like) App:
 * Feed | Explorer | Créer | Profil + Interactive Stories Viewer + Comments + DM shortcut.
 */
@Composable
fun AllGramApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onPublishPost: (platform: String, text: String, hashtag: String) -> Unit,
    onToggleLikePost: (String) -> Unit,
    onToggleBookmarkPost: (String) -> Unit,
    onAddComment: (postId: String, text: String) -> Unit,
    onPostGramStory: (caption: String) -> Unit,
    onToggleFollow: (handle: String) -> Unit,
    onUpdateBio: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFFEC4899)
    var activeTab by remember { mutableStateOf("feed") }
    var search by remember { mutableStateOf("") }
    var draftCaption by remember { mutableStateOf("") }
    var draftTag by remember { mutableStateOf("#${gameState.artist.stageName.replace(" ", "")}") }
    var storyDraft by remember { mutableStateOf("") }
    var viewingStory by remember { mutableStateOf<AllGramStoryRecord?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var commentingPostId by remember { mutableStateOf<String?>(null) }
    var bioDraft by remember(gameState.socialBio) { mutableStateOf(gameState.socialBio) }

    val posts = gameState.socialPosts.filter { it.platform == "allgram" }
    val tabs = listOf(
        AppTabItem("feed", "Feed", "home"),
        AppTabItem("explore", "Explorer", "search"),
        AppTabItem("create", "Créer", "plus"),
        AppTabItem("profile", "Profil", "user")
    )

    StarzAppChrome(
        title = "AllGram",
        subtitle = "${Lot1Catalog.formatCompactNumber(gameState.artist.fans)} abonnés",
        accentColor = accent,
        isOnline = isOnline,
        onBack = { if (viewingStory != null) viewingStory = null else onBack() },
        tabs = if (viewingStory != null) emptyList() else tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it }
    ) {
        val story = viewingStory
        if (story != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { viewingStory = null }
            ) {
                StarzGeneratedArtwork(
                    seed = "story_${story.id}_${story.authorName}",
                    title = story.caption,
                    subtitle = story.authorName,
                    kind = ArtworkKind.BACKSTAGE,
                    accentHex = story.accentHex,
                    widthPx = 540,
                    heightPx = 920,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                )
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StarzGeneratedAvatar(story.authorHandle, story.authorName, accentHex = story.accentHex, sizeDp = 38.dp)
                    Column {
                        Text(story.authorName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text(story.timeLabel, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = story.caption,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    StarzAnimatedEqualizer(
                        isPlaying = true,
                        barColor = Color.White,
                        barCount = 9,
                        modifier = Modifier.size(width = 56.dp, height = 18.dp)
                    )
                }
                Text("Toucher pour fermer", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    "feed" -> {
                        // Stories strip
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            gameState.allGramStories.forEach { st ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { viewingStory = st }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .border(2.5.dp, parseHexColor(st.accentHex, accent), CircleShape)
                                            .padding(3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzGeneratedAvatar(st.authorHandle, st.authorName, accentHex = st.accentHex, sizeDp = 48.dp)
                                    }
                                    Text(st.authorName.take(9), color = p.textSecondary, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                        }

                        if (posts.isEmpty()) {
                            StarzEmptyState("camera", "Aucune publication", "Partage ton premier visuel depuis l'onglet Créer.", accent)
                        } else {
                            posts.forEach { post ->
                                val liked = post.id in gameState.likedPostIds
                                val saved = post.id in gameState.bookmarkedPostIds
                                val followed = post.authorHandle in gameState.followedHandles
                                LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(13.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                            StarzGeneratedAvatar(post.authorHandle, post.authorName, accentHex = post.accentHex, sizeDp = 36.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(post.authorName + if (post.verified) " ✓" else "", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                                Text(post.authorHandle, color = p.textMuted, fontSize = 10.5.sp)
                                            }
                                            if (!post.isPlayer) {
                                                Text(
                                                    if (followed) "Suivi" else "Suivre",
                                                    color = if (followed) p.textMuted else accent,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.clickable { onToggleFollow(post.authorHandle) }
                                                )
                                            }
                                        }
                                        // Generated native Canvas visual (Backstage / Cover)
                                        val isMusicPost = post.text.contains("studio", true) ||
                                            post.text.contains("single", true) ||
                                            post.text.contains("album", true) ||
                                            post.text.contains("son", true) ||
                                            post.hashtag.contains("music", true) ||
                                            post.hashtag.contains("drop", true)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        ) {
                                            StarzGeneratedArtwork(
                                                seed = "allgram_${post.id}_${post.authorName}",
                                                title = post.mediaLabel.ifBlank { post.hashtag.ifBlank { "AllGram Moment" } },
                                                subtitle = post.authorHandle,
                                                kind = if (isMusicPost) ArtworkKind.COVER else ArtworkKind.BACKSTAGE,
                                                accentHex = post.accentHex,
                                                widthPx = 560,
                                                heightPx = 380,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .fillMaxWidth()
                                                    .padding(11.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = post.mediaLabel.ifBlank { post.hashtag.ifBlank { "AllGram Moment" } },
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                if (isMusicPost) {
                                                    StarzAnimatedEqualizer(
                                                        isPlaying = true,
                                                        barColor = Color.White,
                                                        barCount = 6,
                                                        modifier = Modifier.size(width = 28.dp, height = 14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onToggleLikePost(post.id) }) {
                                                    StarzIcon(if (liked) "heart_fill" else "heart", if (liked) accent else p.textPrimary, size = 19.dp)
                                                    Text("${post.likes}", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { commentingPostId = if (commentingPostId == post.id) null else post.id }) {
                                                    StarzIcon("chat", p.textPrimary, size = 18.dp)
                                                    Text("${post.comments}", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            StarzIcon(
                                                if (saved) "bookmark_fill" else "bookmark",
                                                if (saved) accent else p.textSecondary,
                                                size = 18.dp,
                                                modifier = Modifier.clickable { onToggleBookmarkPost(post.id) }
                                            )
                                        }
                                        Text("${post.authorName}  ${post.text}", color = p.textSecondary, fontSize = 12.5.sp, lineHeight = 17.sp)
                                        Text(post.hashtag, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                                        if (commentingPostId == post.id) {
                                            post.commentItems.take(4).forEach { cm ->
                                                Text("${cm.authorName}: ${cm.text}", color = p.textMuted, fontSize = 11.sp)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                                    BasicTextField(
                                                        value = commentDraft,
                                                        onValueChange = { commentDraft = it },
                                                        singleLine = true,
                                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.sp),
                                                        cursorBrush = SolidColor(accent),
                                                        decorationBox = { inner ->
                                                            if (commentDraft.isEmpty()) Text("Ajouter un commentaire…", color = p.textMuted, fontSize = 11.5.sp)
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
                                                        if (commentDraft.isNotBlank()) {
                                                            onAddComment(post.id, commentDraft.trim())
                                                            commentDraft = ""
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "explore" -> {
                        AppSearchField(search, { search = it }, "Rechercher posts, #hashtags…")
                        val filtered = posts.filter { search.isBlank() || it.text.contains(search, true) || it.hashtag.contains(search, true) || it.authorName.contains(search, true) }
                        filtered.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { post ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { activeTab = "feed" }
                                    ) {
                                        StarzGeneratedArtwork(
                                            seed = "explore_${post.id}",
                                            title = post.hashtag.ifBlank { post.authorName },
                                            kind = ArtworkKind.BACKSTAGE,
                                            accentHex = post.accentHex,
                                            widthPx = 300,
                                            heightPx = 300,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                                        )
                                        Text(
                                            post.hashtag.ifBlank { post.authorName },
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "create" -> {
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("Nouvelle publication AllGram", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = draftCaption,
                                        onValueChange = { draftCaption = it },
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                        cursorBrush = SolidColor(accent),
                                        decorationBox = { inner ->
                                            if (draftCaption.isEmpty()) Text("Écris ta légende (concert, studio, drop)…", color = p.textMuted, fontSize = 12.sp)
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
                                            if (draftCaption.isNotBlank()) {
                                                onPublishPost("allgram", draftCaption.trim(), draftTag)
                                                draftCaption = ""
                                                activeTab = "feed"
                                            }
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Publier sur AllGram", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("Publier une Story 24h", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = storyDraft,
                                        onValueChange = { storyDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                        cursorBrush = SolidColor(accent),
                                        decorationBox = { inner ->
                                            if (storyDraft.isEmpty()) Text("Texte de ta story…", color = p.textMuted, fontSize = 12.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.accentPrimary)
                                        .clickable {
                                            onPostGramStory(storyDraft.ifBlank { "Backstage avec l'équipe !" })
                                            storyDraft = ""
                                            activeTab = "feed"
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Ajouter à ma Story", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    else -> {
                        // Profil & edit bio
                        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#EC4899", sizeDp = 58.dp)
                                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceAround) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${posts.count { it.isPlayer }}", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("Posts", color = p.textMuted, fontSize = 10.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(Lot1Catalog.formatCompactNumber(gameState.artist.fans), color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("Fans", color = p.textMuted, fontSize = 10.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${gameState.followedHandles.size}", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                            Text("Suivis", color = p.textMuted, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Text("Bio", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                                    BasicTextField(
                                        value = bioDraft,
                                        onValueChange = { bioDraft = it },
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(accent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(accent)
                                        .clickable { onUpdateBio(bioDraft.trim()) }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Sauvegarder le profil", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
