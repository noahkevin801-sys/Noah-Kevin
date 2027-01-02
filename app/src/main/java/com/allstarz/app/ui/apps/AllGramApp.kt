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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
 * 100% Native Instagram-inspired AllGram UI:
 * - Authentic top bar: "AllGram" typographic logo left, Heart (Notifications) + Send (DM) right + Back to Apps
 * - Horizontal Stories bar with rose-orange-violet gradient rings & "+" badge on player story
 * - Edge-to-edge full-width 4:5 posts (no heavy cards), interactive Likes/Comments/Share/Save, bold hashtags
 * - Authentic Profile layout: Avatar left, 3 stats right, Bio, "Modifier le profil" + "Avatar 3D", Highlights & 3-col post grid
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
    onUpdateBio: (String) -> Unit,
    onOpenAvatar3d: () -> Unit = {}
) {
    val p = LocalStarzPalette.current
    val igBg = Color(0xFF000000)
    val igDivider = Color(0xFF262626)
    val igSubtle = Color(0xFF1C1C1E)
    val igBlue = Color(0xFF0095F6)
    val igPink = Color(0xFFEC4899)
    val igStoryBrush = Brush.linearGradient(
        listOf(
            Color(0xFFFEDA75),
            Color(0xFFFA7E1E),
            Color(0xFFD62976),
            Color(0xFF962FBF)
        )
    )

    var activeTab by remember { mutableStateOf("feed") } // feed | explore | create | profile | notifications | dm
    var profileSubTab by remember { mutableStateOf("grid") } // grid | saved
    var profileEditOpen by remember { mutableStateOf(false) }
    var playingPostId by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var draftCaption by remember { mutableStateOf("") }
    var draftTag by remember { mutableStateOf("#${gameState.artist.stageName.replace(" ", "")}") }
    var storyDraft by remember { mutableStateOf("") }
    var viewingStory by remember { mutableStateOf<AllGramStoryRecord?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var commentingPostId by remember { mutableStateOf<String?>(null) }
    var bioDraft by remember(gameState.socialBio) { mutableStateOf(gameState.socialBio) }
    var sharedPostHint by remember { mutableStateOf<String?>(null) }

    val allPosts = gameState.socialPosts.filter { it.platform == "allgram" }
    val playerHandle = "@${gameState.artist.stageName.lowercase().replace(" ", "")}"

    val storyOverlay = viewingStory
    if (storyOverlay != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(igBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable { viewingStory = null }
        ) {
            StarzGeneratedArtwork(
                seed = "story_${storyOverlay.id}_${storyOverlay.authorName}",
                title = storyOverlay.caption,
                subtitle = storyOverlay.authorName,
                kind = ArtworkKind.BACKSTAGE,
                accentHex = storyOverlay.accentHex,
                widthPx = 540,
                heightPx = 920,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent, Color.Black.copy(alpha = 0.78f))))
            )
            Column(modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(RoundedCornerShape(999.dp)).background(Color.White.copy(alpha = 0.35f))) {
                    Box(modifier = Modifier.fillMaxWidth(0.68f).height(2.5.dp).background(Color.White))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StarzGeneratedAvatar(storyOverlay.authorHandle, storyOverlay.authorName, accentHex = storyOverlay.accentHex, sizeDp = 34.dp)
                        Column {
                            Text(storyOverlay.authorName, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(storyOverlay.timeLabel, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                        }
                    }
                    StarzIcon("close", Color.White, size = 20.dp, modifier = Modifier.clickable { viewingStory = null })
                }
            }
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = storyOverlay.caption,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                StarzAnimatedEqualizer(
                    isPlaying = true,
                    barColor = Color.White,
                    barCount = 9,
                    modifier = Modifier.size(width = 58.dp, height = 18.dp)
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(igBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Authentic Instagram Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StarzIcon(
                    name = "back",
                    tint = Color.White,
                    size = 20.dp,
                    strokeWidthDp = 2.2f,
                    modifier = Modifier.clickable {
                        if (activeTab in listOf("notifications", "dm")) activeTab = "feed" else onBack()
                    }
                )
                Text(
                    text = when (activeTab) {
                        "notifications" -> "Notifications"
                        "dm" -> playerHandle.removePrefix("@")
                        "profile" -> playerHandle.removePrefix("@")
                        else -> "AllGram"
                    },
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = if (activeTab == "feed") FontFamily.Serif else FontFamily.SansSerif,
                    fontStyle = if (activeTab == "feed") FontStyle.Italic else FontStyle.Normal,
                    letterSpacing = (-0.5).sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.clickable { activeTab = if (activeTab == "notifications") "feed" else "notifications" }) {
                    StarzIcon(
                        if (activeTab == "notifications") "heart_fill" else "heart",
                        if (activeTab == "notifications") igPink else Color.White,
                        size = 22.dp,
                        strokeWidthDp = 2.1f
                    )
                    if (gameState.notifications.any { !it.read }) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3040))
                        )
                    }
                }
                Box(modifier = Modifier.clickable { activeTab = if (activeTab == "dm") "feed" else "dm" }) {
                    StarzIcon("send", if (activeTab == "dm") igBlue else Color.White, size = 21.dp, strokeWidthDp = 2.1f)
                }
            }
        }

        // Main Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                "feed" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Horizontal Stories Bar
                        val playerStory = gameState.allGramStories.firstOrNull { it.isPlayer }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.clickable {
                                    if (playerStory != null) viewingStory = playerStory else activeTab = "create"
                                }
                            ) {
                                Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (playerStory != null) Modifier.border(2.5.dp, igStoryBrush, CircleShape)
                                                else Modifier.border(1.2.dp, Color(0xFF3A3A3C), CircleShape)
                                            )
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#EC4899", sizeDp = 58.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(igBlue)
                                            .border(2.dp, igBg, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon("plus", Color.White, size = 12.dp, strokeWidthDp = 2.8f)
                                    }
                                }
                                Text("Votre story", color = Color.White, fontSize = 11.sp, maxLines = 1)
                            }

                            gameState.allGramStories.filterNot { it.isPlayer }.forEach { st ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.clickable { viewingStory = st }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .border(2.6.dp, igStoryBrush, CircleShape)
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzGeneratedAvatar(st.authorHandle, st.authorName, accentHex = st.accentHex, sizeDp = 58.dp)
                                    }
                                    Text(st.authorName.take(10), color = Color(0xFFE5E5EA), fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(igDivider))

                        if (allPosts.isEmpty()) {
                            StarzEmptyState("camera", "Aucune publication", "Partage ton premier visuel depuis l'onglet Créer.", igPink)
                        } else {
                            allPosts.forEach { post ->
                                val liked = post.id in gameState.likedPostIds
                                val saved = post.id in gameState.bookmarkedPostIds
                                val followed = post.authorHandle in gameState.followedHandles
                                val isMusicPost = post.mediaLabel.isNotBlank() ||
                                    post.text.contains("studio", true) ||
                                    post.text.contains("single", true) ||
                                    post.text.contains("album", true) ||
                                    post.text.contains("son", true)
                                val isPlayingHere = playingPostId == post.id

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Edge-to-edge post header
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, igStoryBrush, CircleShape)
                                                .padding(2.dp)
                                        ) {
                                            StarzGeneratedAvatar(post.authorHandle, post.authorName, accentHex = post.accentHex, sizeDp = 32.dp)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(post.authorName, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                                if (post.verified) StarzVerifiedBadge(tint = igBlue, sizeDp = 13)
                                            }
                                            Text(post.mediaLabel.ifBlank { post.authorHandle }, color = Color(0xFFA8A8A8), fontSize = 11.sp, maxLines = 1)
                                        }
                                        if (!post.isPlayer) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (followed) igSubtle else igBlue.copy(alpha = 0.18f))
                                                    .clickable { onToggleFollow(post.authorHandle) }
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    if (followed) "Suivi(e)" else "Suivre",
                                                    color = if (followed) Color.White else igBlue,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        StarzIcon("more_horiz", Color.White, size = 18.dp)
                                    }

                                    // Edge-to-edge full-width visual (4:5 ratio)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.92f)
                                            .clickable { onToggleLikePost(post.id) }
                                    ) {
                                        StarzGeneratedArtwork(
                                            seed = "allgram_${post.id}_${post.authorName}",
                                            title = post.mediaLabel.ifBlank { post.hashtag.ifBlank { "AllGram Moment" } },
                                            subtitle = post.authorHandle,
                                            kind = if (isMusicPost) ArtworkKind.COVER else ArtworkKind.BACKSTAGE,
                                            accentHex = post.accentHex,
                                            widthPx = 640,
                                            heightPx = 700,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isMusicPost) {
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(12.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(Color.Black.copy(alpha = 0.68f))
                                                    .clickable { playingPostId = if (isPlayingHere) null else post.id }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                StarzAnimatedEqualizer(
                                                    isPlaying = isPlayingHere,
                                                    barColor = Color.White,
                                                    barCount = 4,
                                                    modifier = Modifier.size(width = 18.dp, height = 11.dp)
                                                )
                                                Text(
                                                    if (isPlayingHere) "En lecture" else "Audio",
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Instagram Action Row: Heart, Comment, Share (left) | Bookmark (right)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StarzIcon(
                                                if (liked) "heart_fill" else "heart",
                                                if (liked) Color(0xFFFF3040) else Color.White,
                                                size = 23.dp,
                                                strokeWidthDp = 2.1f,
                                                modifier = Modifier.clickable { onToggleLikePost(post.id) }
                                            )
                                            StarzIcon(
                                                "chat",
                                                Color.White,
                                                size = 22.dp,
                                                strokeWidthDp = 2.1f,
                                                modifier = Modifier.clickable {
                                                    commentingPostId = if (commentingPostId == post.id) null else post.id
                                                }
                                            )
                                            StarzIcon(
                                                "send",
                                                Color.White,
                                                size = 21.dp,
                                                strokeWidthDp = 2.1f,
                                                modifier = Modifier.clickable {
                                                    sharedPostHint = "Publication de ${post.authorName} partagée en DM"
                                                }
                                            )
                                        }
                                        StarzIcon(
                                            if (saved) "bookmark_fill" else "bookmark",
                                            Color.White,
                                            size = 22.dp,
                                            strokeWidthDp = 2.1f,
                                            modifier = Modifier.clickable { onToggleBookmarkPost(post.id) }
                                        )
                                    }

                                    // Likes + Caption with bold author & hashtags
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${Lot1Catalog.formatCompactNumber(post.likes.toLong())} J'aime",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                                    append(post.authorHandle.removePrefix("@"))
                                                    append(" ")
                                                }
                                                withStyle(SpanStyle(color = Color(0xFFF5F5F5))) {
                                                    append(post.text)
                                                }
                                                if (post.hashtag.isNotBlank()) {
                                                    append(" ")
                                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFE0F1FF))) {
                                                        append(post.hashtag)
                                                    }
                                                }
                                            },
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        )
                                        if (post.comments > 0 || post.commentItems.isNotEmpty()) {
                                            Text(
                                                text = "Voir les ${maxOf(post.comments, post.commentItems.size)} commentaires",
                                                color = Color(0xFFA8A8A8),
                                                fontSize = 12.sp,
                                                modifier = Modifier.clickable {
                                                    commentingPostId = if (commentingPostId == post.id) null else post.id
                                                }
                                            )
                                        }

                                        if (commentingPostId == post.id) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                post.commentItems.take(4).forEach { cm ->
                                                    Text(
                                                        text = buildAnnotatedString {
                                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                                                append("${cm.authorName} ")
                                                            }
                                                            withStyle(SpanStyle(color = Color(0xFFE5E5EA))) {
                                                                append(cm.text)
                                                            }
                                                        },
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(igSubtle)
                                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    BasicTextField(
                                                        value = commentDraft,
                                                        onValueChange = { commentDraft = it },
                                                        singleLine = true,
                                                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                                        cursorBrush = SolidColor(igBlue),
                                                        decorationBox = { inner ->
                                                            if (commentDraft.isEmpty()) Text("Ajouter un commentaire…", color = Color(0xFF8E8E93), fontSize = 12.sp)
                                                            inner()
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        "Publier",
                                                        color = if (commentDraft.isNotBlank()) igBlue else igBlue.copy(alpha = 0.45f),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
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

                                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(igDivider))
                                }
                            }
                        }
                    }
                }

                "explore" -> {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            AppSearchField(search, { search = it }, "Rechercher")
                        }
                        val filtered = allPosts.filter {
                            search.isBlank() || it.text.contains(search, true) || it.hashtag.contains(search, true) || it.authorName.contains(search, true)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            filtered.chunked(3).forEach { rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    rowItems.forEach { post ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clickable { activeTab = "feed" }
                                        ) {
                                            StarzGeneratedArtwork(
                                                seed = "explore_${post.id}",
                                                title = post.hashtag.ifBlank { post.authorName },
                                                kind = ArtworkKind.BACKSTAGE,
                                                accentHex = post.accentHex,
                                                widthPx = 240,
                                                heightPx = 240,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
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
                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Nouvelle publication", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = draftCaption,
                                        onValueChange = { draftCaption = it },
                                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                        cursorBrush = SolidColor(igBlue),
                                        decorationBox = { inner ->
                                            if (draftCaption.isEmpty()) Text("Écrivez une légende…", color = p.textMuted, fontSize = 12.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(72.dp)
                                    )
                                }
                                LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = draftTag,
                                        onValueChange = { draftTag = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = igBlue, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                                        cursorBrush = SolidColor(igBlue),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(igBlue)
                                        .clickable {
                                            if (draftCaption.isNotBlank()) {
                                                onPublishPost("allgram", draftCaption.trim(), draftTag)
                                                draftCaption = ""
                                                activeTab = "feed"
                                            }
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Partager", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Nouvelle Story", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                LiquidGlassSubtleCard(cornerRadius = 12.dp, contentPadding = PaddingValues(11.dp)) {
                                    BasicTextField(
                                        value = storyDraft,
                                        onValueChange = { storyDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                        cursorBrush = SolidColor(igPink),
                                        decorationBox = { inner ->
                                            if (storyDraft.isEmpty()) Text("Texte de votre story…", color = p.textMuted, fontSize = 12.5.sp)
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(igStoryBrush)
                                        .clickable {
                                            onPostGramStory(storyDraft.ifBlank { "Backstage avec l'équipe !" })
                                            storyDraft = ""
                                            activeTab = "feed"
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Ajouter à votre story", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                "notifications" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Activité récente", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        val feedNotifs = gameState.notifications.take(10)
                        if (feedNotifs.isEmpty()) {
                            Text("Aucune notification récente.", color = Color(0xFF8E8E93), fontSize = 13.sp)
                        } else {
                            feedNotifs.forEach { n ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StarzGeneratedAvatar(n.id, n.title, accentHex = "#EC4899", sizeDp = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(n.message, color = Color(0xFFA8A8A8), fontSize = 11.5.sp, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }

                "dm" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Messages", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        gameState.chatThreads.take(8).forEach { th ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeTab = "feed" }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StarzGeneratedAvatar(th.contactId, th.contactName, accentHex = "#EC4899", sizeDp = 48.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(th.contactName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        th.messages.lastOrNull()?.text ?: th.contactRole,
                                        color = Color(0xFF8E8E93),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StarzIcon("camera", Color(0xFF8E8E93), size = 19.dp)
                            }
                        }
                    }
                }

                else -> {
                    // Authentic Instagram Profile Page
                    val myPosts = allPosts.filter { it.isPlayer }.ifEmpty { allPosts.take(6) }
                    val gridPosts = if (profileSubTab == "saved") allPosts.filter { it.id in gameState.bookmarkedPostIds } else myPosts

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top row: Avatar left + 3 Stats right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(CircleShape)
                                        .border(2.2.dp, igStoryBrush, CircleShape)
                                        .padding(4.dp)
                                ) {
                                    StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#EC4899", sizeDp = 74.dp)
                                }
                                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${allPosts.count { it.isPlayer }}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        Text("Publications", color = Color.White, fontSize = 11.5.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        val igFollowers = maxOf(gameState.artist.subscribers, gameState.artist.onlineFollowerCount)
                                        Text(Lot1Catalog.formatCompactNumber(igFollowers), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        Text("Followers", color = Color.White, fontSize = 11.5.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${gameState.followedHandles.size}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        Text("Suivis", color = Color.White, fontSize = 11.5.sp)
                                    }
                                }
                            }

                            // Name + Bio
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(gameState.artist.stageName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    StarzVerifiedBadge(tint = igBlue, sizeDp = 13)
                                }
                                Text(gameState.socialBio, color = Color(0xFFE5E5EA), fontSize = 13.sp, lineHeight = 17.sp)
                            }

                            // Modifier le profil / Avatar 3D action row
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(igSubtle)
                                        .clickable { profileEditOpen = !profileEditOpen }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Modifier le profil", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(igSubtle)
                                        .clickable { onOpenAvatar3d() }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Avatar 3D", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (profileEditOpen) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(igSubtle)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BasicTextField(
                                        value = bioDraft,
                                        onValueChange = { bioDraft = it },
                                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                        cursorBrush = SolidColor(igBlue),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "Enregistrer",
                                        color = igBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            onUpdateBio(bioDraft.trim())
                                            profileEditOpen = false
                                        }
                                    )
                                }
                            }

                            // Stories à la une (Highlights)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                listOf(
                                    Triple("Alltify", "#10B981", "${Lot1Catalog.formatCompactNumber(gameState.artist.totalStreams)} streams cumulés"),
                                    Triple("Concerts", "#F59E0B", "${gameState.artist.concertsPlayed} concerts joués"),
                                    Triple("Palmarès", "#EAB308", "${gameState.awardWins.count { it.won }} trophée(s) AllAwards")
                                ).forEach { hl ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clickable {
                                            viewingStory = AllGramStoryRecord(
                                                id = "hl_${hl.first}",
                                                authorName = hl.first,
                                                authorHandle = playerHandle,
                                                isPlayer = true,
                                                caption = hl.third,
                                                accentHex = hl.second,
                                                timeLabel = "À la une"
                                            )
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, Color(0xFF3A3A3C), CircleShape)
                                                .padding(3.dp)
                                        ) {
                                            StarzGeneratedArtwork(
                                                seed = "hl_${hl.first}",
                                                title = hl.first,
                                                kind = ArtworkKind.PORTRAIT,
                                                accentHex = hl.second,
                                                widthPx = 120,
                                                heightPx = 120,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        }
                                        Text(hl.first, color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // Profile sub-tabs (3x3 Grid | Saved)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("grid" to "grid", "saved" to "bookmark").forEach { (id, icon) ->
                                val active = profileSubTab == id
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { profileSubTab = id },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp)) {
                                        StarzIcon(icon, if (active) Color.White else Color(0xFF8E8E93), size = 20.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.5.dp)
                                            .background(if (active) Color.White else igDivider)
                                    )
                                }
                            }
                        }

                        // 3-Column Photo / Publication Grid
                        if (gridPosts.isEmpty()) {
                            StarzEmptyState("grid", "Aucune publication", "Partagez des photos ou enregistrez des posts.", igPink)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                gridPosts.chunked(3).forEach { rowPosts ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        rowPosts.forEach { gp ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clickable { activeTab = "feed" }
                                            ) {
                                                StarzGeneratedArtwork(
                                                    seed = "ig_grid_${gp.id}",
                                                    title = gp.hashtag.ifBlank { gp.authorName },
                                                    kind = ArtworkKind.BACKSTAGE,
                                                    accentHex = gp.accentHex,
                                                    widthPx = 220,
                                                    heightPx = 220,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        repeat(3 - rowPosts.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sharedPostHint != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF262626))
                        .clickable { sharedPostHint = null }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(sharedPostHint!!, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Authentic Bottom Instagram Navigation Bar
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(igDivider))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(igBg)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "feed" to "home",
                "explore" to "search",
                "create" to "plus",
                "profile" to "user"
            ).forEach { (id, icon) ->
                val sel = activeTab == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { activeTab = id },
                    contentAlignment = Alignment.Center
                ) {
                    if (id == "profile") {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(if (sel) 2.dp else 0.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                                .padding(2.dp)
                        ) {
                            StarzGeneratedAvatar(gameState.playerId, gameState.artist.stageName, accentHex = "#EC4899", sizeDp = 24.dp)
                        }
                    } else {
                        StarzIcon(
                            icon,
                            if (sel) Color.White else Color(0xFF8E8E93),
                            size = 23.dp,
                            strokeWidthDp = if (sel) 2.4f else 1.8f
                        )
                    }
                }
            }
        }
    }
}
