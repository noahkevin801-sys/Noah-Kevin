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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllPressArticleRecord
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor

/**
 * Full Native AllPress Digital Press Magazine:
 * À la une | Rubriques | Recherche | Favoris + Full Article Reader view.
 */
@Composable
fun AllPressApp(
    gameState: AllStarzGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onToggleSaveArticle: (String) -> Unit,
    onMarkArticleRead: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    val accent = Color(0xFF6366F1)
    var activeTab by remember { mutableStateOf("headlines") }
    var category by remember { mutableStateOf("Toutes") }
    var search by remember { mutableStateOf("") }
    var readingArticle by remember { mutableStateOf<AllPressArticleRecord?>(null) }

    val cats = listOf("Toutes", "Musique", "Business", "Tendances", "Tournées", "Récompenses", "Crises")
    val articles = gameState.pressArticles

    val tabs = listOf(
        AppTabItem("headlines", "À la une", "newspaper"),
        AppTabItem("search", "Recherche", "search"),
        AppTabItem("saved", "Sauvés", "bookmark")
    )

    StarzAppChrome(
        title = "AllPress",
        subtitle = "Média officiel de l'industrie musicale",
        accentColor = accent,
        isOnline = isOnline,
        onBack = { if (readingArticle != null) readingArticle = null else onBack() },
        tabs = if (readingArticle != null) emptyList() else tabs,
        activeTabId = activeTab,
        onSelectTab = { activeTab = it }
    ) {
        val art = readingArticle
        if (art != null) {
            val saved = art.id in gameState.savedArticleIds
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${art.category.uppercase()} · ${art.readTimeMin} min de lecture",
                        color = parseHexColor(art.accentHex, accent),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    StarzIcon(
                        if (saved) "bookmark_fill" else "bookmark",
                        if (saved) accent else p.textSecondary,
                        size = 20.dp,
                        modifier = Modifier.clickable { onToggleSaveArticle(art.id) }
                    )
                }
                Text(art.title, color = p.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 26.sp)
                Text(art.subtitle, color = p.textSecondary, fontSize = 13.5.sp, lineHeight = 19.sp)
                Text("Par ${art.author} · ${art.dateLabel}", color = p.textMuted, fontSize = 11.sp)
                LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(15.dp)) {
                    Text(art.body, color = p.textPrimary, fontSize = 13.5.sp, lineHeight = 21.sp)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    "headlines" -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            cats.forEach { c ->
                                LiquidGlassSubtleCard(
                                    cornerRadius = 999.dp,
                                    priority = category == c,
                                    onClick = { category = c },
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(c, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        val filtered = articles.filter { category == "Toutes" || it.category.equals(category, true) }
                        filtered.forEach { item ->
                            val isSaved = item.id in gameState.savedArticleIds
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 20.dp,
                                highlighted = item.isBreaking,
                                onClick = {
                                    onMarkArticleRead(item.id)
                                    readingArticle = item
                                },
                                contentPadding = PaddingValues(13.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(parseHexColor(item.accentHex, accent).copy(alpha = 0.22f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                if (item.isBreaking) "FLASH · ${item.category}" else item.category,
                                                color = parseHexColor(item.accentHex, accent),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(item.dateLabel, color = p.textMuted, fontSize = 10.sp)
                                    }
                                    Text(item.title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 19.sp)
                                    Text(item.subtitle, color = p.textSecondary, fontSize = 12.sp, maxLines = 2)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${item.readTimeMin} min · ${if (item.id in gameState.readArticleIds) "Lu" else "Nouveau"}", color = p.textMuted, fontSize = 10.sp)
                                        StarzIcon(
                                            if (isSaved) "bookmark_fill" else "bookmark",
                                            if (isSaved) accent else p.textMuted,
                                            size = 15.dp,
                                            modifier = Modifier.clickable { onToggleSaveArticle(item.id) }
                                        )
                                    }
                                }
                            }
                        }

                        if (gameState.streamNews.isNotEmpty()) {
                            Text("Dépêches rapides", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            gameState.streamNews.take(6).forEach { n ->
                                LiquidGlassSubtleCard(cornerRadius = 14.dp, contentPadding = PaddingValues(11.dp)) {
                                    Text("${n.title} — ${n.detail}", color = p.textSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    "search" -> {
                        AppSearchField(search, { search = it }, "Rechercher un article, sujet…")
                        val hits = articles.filter { search.isBlank() || it.title.contains(search, true) || it.body.contains(search, true) }
                        if (hits.isEmpty()) StarzEmptyState("search", "Aucun article trouvé", "Essaie un mot-clé différent.", accent)
                        hits.forEach { item ->
                            LiquidGlassSubtleCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                onClick = { readingArticle = item },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Text(item.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    else -> {
                        val savedList = articles.filter { it.id in gameState.savedArticleIds }
                        if (savedList.isEmpty()) {
                            StarzEmptyState("bookmark", "Aucun article sauvegardé", "Touchez le signet d'un article pour le retrouver ici.", accent)
                        } else {
                            savedList.forEach { item ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 18.dp,
                                    onClick = { readingArticle = item },
                                    contentPadding = PaddingValues(13.dp)
                                ) {
                                    Text(item.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
