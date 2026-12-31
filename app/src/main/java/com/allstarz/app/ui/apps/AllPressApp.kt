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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.graphics.ArtworkKind
import com.allstarz.app.core.graphics.StarzGeneratedArtwork
import com.allstarz.app.core.model.AllPressArticleRecord
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllPress Magazine App — Apple News / Music Press Editorial UI.
 */
@Composable
fun AllPressApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onToggleSaveArticle: (String) -> Unit,
    onMarkArticleRead: (String) -> Unit
) {
    val bgRoot = Color(0xFF0A0A0D)
    val bgCard = Color(0xFF17171C)
    val bgElevated = Color(0xFF222229)
    val newsCoral = Color(0xFFFA2D48)
    val borderSubtle = Color.White.copy(alpha = 0.08f)

    var activeTab by remember { mutableStateOf("headlines") } // headlines | search | saved
    var category by remember { mutableStateOf("Toutes") }
    var search by remember { mutableStateOf("") }
    var readingArticle by remember { mutableStateOf<AllPressArticleRecord?>(null) }

    val cats = listOf("Toutes", "Musique", "Business", "Tendances", "Tournées", "Récompenses", "Crises")
    val articles = gameState.pressArticles

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgRoot)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Apple News Editorial Masthead
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(bgElevated)
                        .border(1.dp, borderSubtle, CircleShape)
                        .clickable { if (readingArticle != null) readingArticle = null else onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    StarzIcon("back", Color.White, size = 16.dp)
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ALLPRESS",
                            color = Color.White,
                            fontFamily = FontFamily.Serif,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(newsCoral)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("À LA UNE", color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Text(
                        text = "Édition S${gameState.artist.weeksActive}" + if (isOnline) " • Dépêches Live" else " • Presse Musicale",
                        color = Color(0xFF9A9AA6),
                        fontSize = 11.sp
                    )
                }
            }
        }

        val art = readingArticle
        if (art != null) {
            val saved = art.id in gameState.savedArticleIds
            val tagColor = parseHexColor(art.accentHex, newsCoral)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StarzGeneratedArtwork(
                    seed = "press_${art.id}",
                    title = art.title,
                    subtitle = art.category,
                    kind = ArtworkKind.POST_COVER,
                    accentHex = art.accentHex,
                    widthPx = 640,
                    heightPx = 360,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${art.category.uppercase()} · ${art.readTimeMin} MIN DE LECTURE",
                        color = tagColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    StarzIcon(
                        name = if (saved) "bookmark_fill" else "bookmark",
                        tint = if (saved) newsCoral else Color(0xFF9A9AA6),
                        size = 20.dp,
                        modifier = Modifier.clickable { onToggleSaveArticle(art.id) }
                    )
                }
                Text(
                    text = art.title,
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 29.sp
                )
                Text(art.subtitle, color = Color(0xFFD4D4DE), fontSize = 14.sp, lineHeight = 20.sp)
                Text("Par ${art.author} · ${art.dateLabel}", color = Color(0xFF8E8E98), fontSize = 11.5.sp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgCard)
                        .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Text(art.body, color = Color(0xFFE4E4EC), fontSize = 14.5.sp, lineHeight = 22.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    "headlines" -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            cats.forEach { c ->
                                val selected = category == c
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) newsCoral else bgCard)
                                        .border(1.dp, if (selected) newsCoral else borderSubtle, RoundedCornerShape(999.dp))
                                        .clickable { category = c }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(c, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        val filtered = articles.filter { category == "Toutes" || it.category.equals(category, true) }
                        val topStory = filtered.firstOrNull()
                        val secondaryStories = if (filtered.size > 1) filtered.drop(1) else emptyList()

                        // Top Story ("À la une") Large Featured Magazine Card
                        if (topStory != null) {
                            val topSaved = topStory.id in gameState.savedArticleIds
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(20.dp))
                                    .clickable {
                                        onMarkArticleRead(topStory.id)
                                        readingArticle = topStory
                                    }
                            ) {
                                Box {
                                    StarzGeneratedArtwork(
                                        seed = "press_${topStory.id}",
                                        title = topStory.title,
                                        subtitle = topStory.category,
                                        kind = ArtworkKind.POST_COVER,
                                        accentHex = topStory.accentHex,
                                        widthPx = 640,
                                        heightPx = 360,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(172.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(newsCoral)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (topStory.isBreaking) "EXCLUSIF · FLASH" else topStory.category.uppercase(),
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(15.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = topStory.title,
                                        color = Color.White,
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 24.sp
                                    )
                                    Text(
                                        text = topStory.subtitle,
                                        color = Color(0xFFB5B5C2),
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${topStory.author} · ${topStory.readTimeMin} min de lecture",
                                            color = Color(0xFF8E8E98),
                                            fontSize = 11.sp
                                        )
                                        StarzIcon(
                                            name = if (topSaved) "bookmark_fill" else "bookmark",
                                            tint = if (topSaved) newsCoral else Color(0xFF8E8E98),
                                            size = 16.dp,
                                            modifier = Modifier.clickable { onToggleSaveArticle(topStory.id) }
                                        )
                                    }
                                }
                            }
                        }

                        // Secondary Articles List (Left headline/meta, Right square thumbnail)
                        secondaryStories.forEach { item ->
                            val isSaved = item.id in gameState.savedArticleIds
                            val catCol = parseHexColor(item.accentHex, newsCoral)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                                    .clickable {
                                        onMarkArticleRead(item.id)
                                        readingArticle = item
                                    }
                                    .padding(13.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (item.isBreaking) "FLASH · ${item.category.uppercase()}" else item.category.uppercase(),
                                        color = catCol,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 19.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.readTimeMin} min · ${item.dateLabel}",
                                            color = Color(0xFF8E8E98),
                                            fontSize = 10.5.sp
                                        )
                                        StarzIcon(
                                            name = if (isSaved) "bookmark_fill" else "bookmark",
                                            tint = if (isSaved) newsCoral else Color(0xFF8E8E98),
                                            size = 14.dp,
                                            modifier = Modifier.clickable { onToggleSaveArticle(item.id) }
                                        )
                                    }
                                }
                                StarzGeneratedArtwork(
                                    seed = "press_${item.id}",
                                    title = item.title,
                                    subtitle = item.category,
                                    kind = ArtworkKind.POST_COVER,
                                    accentHex = item.accentHex,
                                    widthPx = 180,
                                    heightPx = 180,
                                    modifier = Modifier
                                        .size(78.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }

                        if (gameState.streamNews.isNotEmpty()) {
                            Text("Dépêches express", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            gameState.streamNews.take(6).forEach { n ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(bgCard)
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(newsCoral)
                                    )
                                    Text("${n.title} — ${n.detail}", color = Color(0xFFD4D4DE), fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    "search" -> {
                        AppSearchField(search, { search = it }, "Rechercher un article, sujet…")
                        val hits = articles.filter { search.isBlank() || it.title.contains(search, true) || it.body.contains(search, true) }
                        if (hits.isEmpty()) StarzEmptyState("search", "Aucun article trouvé", "Essaie un mot-clé différent.", newsCoral)
                        hits.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(bgCard)
                                    .border(1.dp, borderSubtle, RoundedCornerShape(15.dp))
                                    .clickable { readingArticle = item }
                                    .padding(13.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.category.uppercase(), color = newsCoral, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                    Text(item.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                                StarzIcon("arrow_up", Color(0xFF8E8E98), size = 14.dp)
                            }
                        }
                    }

                    else -> {
                        val savedList = articles.filter { it.id in gameState.savedArticleIds }
                        if (savedList.isEmpty()) {
                            StarzEmptyState("bookmark", "Aucun article sauvegardé", "Touchez le signet d'un article pour le retrouver ici.", newsCoral)
                        } else {
                            savedList.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(bgCard)
                                        .border(1.dp, borderSubtle, RoundedCornerShape(15.dp))
                                        .clickable { readingArticle = item }
                                        .padding(13.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.category.uppercase(), color = newsCoral, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                        Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    StarzIcon(
                                        "bookmark_fill",
                                        newsCoral,
                                        size = 16.dp,
                                        modifier = Modifier.clickable { onToggleSaveArticle(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Apple News Bottom Nav
            Row(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .background(Color(0xFF121216))
                    .border(1.dp, borderSubtle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    Triple("headlines", "À la une", "newspaper"),
                    Triple("search", "Recherche", "search"),
                    Triple("saved", "Sauvegardés", "bookmark")
                ).forEach { (id, lbl, icon) ->
                    val active = activeTab == id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = id }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StarzIcon(icon, if (active) newsCoral else Color(0xFF8E8E98), size = 19.dp)
                        Text(lbl, color = if (active) newsCoral else Color(0xFF8E8E98), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
