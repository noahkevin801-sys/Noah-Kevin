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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LiquidGlassSubtleCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.engine.ChatAiEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.studio.parseHexColor

private data class StarzMiniApp(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: String,
    val colorHex: String
)

private val ALL_INTERNAL_APPS = listOf(
    StarzMiniApp("allx", "AllX", "Actus & buzz", "megaphone", "#0EA5E9"),
    StarzMiniApp("allgram", "AllGram", "Feed & fans", "camera", "#EC4899"),
    StarzMiniApp("alltok", "AllTok", "Viralité", "play", "#8B5CF6"),
    StarzMiniApp("alltify", "Alltify", "Streaming", "mic", "#10B981"),
    StarzMiniApp("allbank", "AllFinance", "Trésorerie", "wallet", "#22C55E"),
    StarzMiniApp("allpress", "AllPress", "Médias", "newspaper", "#64748B"),
    StarzMiniApp("allradio", "AllRadio", "12 radios", "radio", "#F97316"),
    StarzMiniApp("allawards", "AllAwards", "6 cérémonies", "trophy", "#EAB308"),
    StarzMiniApp("alldeals", "AllDeals", "Contrats", "briefcase", "#6366F1"),
    StarzMiniApp("brands", "Starz Brands", "11 marques", "sparkles", "#F43F5E"),
    StarzMiniApp("forbes", "All Forbes", "Patrimoine", "chart", "#D97706"),
    StarzMiniApp("snap", "Snap Starz", "Stories", "camera", "#FACC15"),
    StarzMiniApp("alldrama", "AllDrama", "Crises", "bell", "#EF4444"),
    StarzMiniApp("allgpt", "AllGPT", "Conseiller", "sparkles", "#38BDF8")
)

/**
 * LOT 5 Complete Internal Smartphone Ecosystem (14 apps natively ported in Jetpack Compose).
 * Auto-hides the global floating dock when inside any fullscreen app.
 */
@Composable
fun AppsEcosystemScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    initialAppId: String? = null,
    onImmersiveChange: (Boolean) -> Unit,
    onPublishPost: (platform: String, text: String, hashtag: String) -> Unit,
    onLaunchViralChallenge: (songId: String) -> Unit,
    onPitchPlaylist: (playlistId: String) -> Unit,
    onPitchRadio: (stationId: String, songId: String) -> Unit,
    onEnterAward: (ceremonyId: String, categoryId: String) -> Unit,
    onSignDeal: (dealId: String) -> Unit,
    onSignBrand: (brandId: String) -> Unit,
    onAcceptJob: (jobId: String) -> Unit,
    onPostSnap: (caption: String, filterId: String, sticker: String) -> Unit,
    onOpenDramaModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var activeAppId by remember(initialAppId) { mutableStateOf(initialAppId) }

    LaunchedEffect(activeAppId) {
        onImmersiveChange(activeAppId != null)
    }

    if (activeAppId == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Écosystème Apps",
                    color = p.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "14 applications connectées à ta carrière, tes streams et ta réputation.",
                    color = p.textSecondary,
                    fontSize = 12.5.sp
                )

                ALL_INTERNAL_APPS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { app ->
                            val accent = parseHexColor(app.colorHex, p.accentPrimary)
                            val showAlert = app.id == "alldrama" &&
                                (gameState.dramaEngine.activeMajor != null || gameState.dramaEngine.activeMinor != null)
                            LiquidGlassCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 24.dp,
                                highlighted = showAlert,
                                onClick = {
                                    if (app.id == "alldrama") {
                                        onOpenDramaModal()
                                    } else {
                                        activeAppId = app.id
                                    }
                                },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accent.copy(alpha = 0.24f))
                                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon(app.icon, accent, size = 20.dp, strokeWidthDp = 2.1f)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            color = p.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (showAlert) "CRISE ACTIVE" else app.subtitle,
                                            color = if (showAlert) p.accentRose else p.textMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val appMeta = ALL_INTERNAL_APPS.firstOrNull { it.id == activeAppId }
        AppFullScreenScaffold(
            title = appMeta?.label ?: activeAppId!!.uppercase(),
            accentColor = parseHexColor(appMeta?.colorHex ?: "#7C3AED", p.accentPrimary),
            onBack = { activeAppId = null }
        ) {
            when (activeAppId) {
                "allx", "allgram" -> SocialFeedAppContent(
                    platform = activeAppId!!,
                    gameState = gameState,
                    onPublishPost = onPublishPost
                )
                "alltok" -> AllTokAppContent(
                    gameState = gameState,
                    onLaunchChallenge = onLaunchViralChallenge,
                    onPublishPost = onPublishPost
                )
                "alltify" -> AlltifyAppContent(
                    gameState = gameState,
                    catalogs = catalogs,
                    onPitchPlaylist = onPitchPlaylist
                )
                "allbank" -> AllFinanceAppContent(gameState)
                "allpress" -> AllPressAppContent(gameState)
                "allradio" -> AllRadioAppContent(gameState, catalogs, onPitchRadio)
                "allawards" -> AllAwardsAppContent(gameState, catalogs, onEnterAward)
                "alldeals" -> AllDealsAndIndustryContent(gameState, catalogs, onSignDeal, onAcceptJob)
                "brands" -> StarzBrandsContent(gameState, catalogs, onSignBrand)
                "forbes" -> AllForbesContent(gameState, catalogs)
                "snap" -> SnapStarzContent(gameState, catalogs, onPostSnap)
                "allgpt" -> AllGptContent(gameState)
            }
        }
    }
}

@Composable
private fun AppFullScreenScaffold(
    title: String,
    accentColor: Color,
    onBack: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val p = LocalStarzPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgPage)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassCard(
                    modifier = Modifier.size(42.dp),
                    cornerRadius = 999.dp,
                    onClick = onBack,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        StarzIcon("back", p.textPrimary, size = 18.dp, strokeWidthDp = 2.3f)
                    }
                }
                Text(title, color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SocialFeedAppContent(
    platform: String,
    gameState: AllStarzGameState,
    onPublishPost: (platform: String, text: String, hashtag: String) -> Unit
) {
    val p = LocalStarzPalette.current
    var draft by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("#${gameState.artist.stageName.replace(" ", "")}") }

    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (platform == "allx") "Publier un post AllX" else "Partager sur AllGram",
                color = p.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(11.dp)) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(p.accentPrimary),
                    decorationBox = { inner ->
                        if (draft.isEmpty()) Text("Annonce un single, un concert ou parle à tes fans…", color = p.textMuted, fontSize = 12.sp)
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tag, color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.accentPrimary)
                        .clickable {
                            if (draft.isNotBlank()) {
                                onPublishPost(platform, draft.trim(), tag)
                                draft = ""
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text("Publier", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    val posts = gameState.socialPosts.filter { it.platform == platform }
    if (posts.isEmpty()) {
        Text("Aucun post pour le moment. Publie ton premier message pour booster ta hype !", color = p.textMuted, fontSize = 12.5.sp)
    } else {
        posts.forEach { post ->
            LiquidGlassSubtleCard(cornerRadius = 20.dp, contentPadding = PaddingValues(13.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(post.authorName, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(post.authorHandle, color = p.textMuted, fontSize = 11.sp)
                    }
                    Text(post.text, color = p.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                    Text("${post.hashtag} · ❤ ${post.likes}  ↻ ${post.reposts}  💬 ${post.comments}", color = p.accentSky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AllTokAppContent(
    gameState: AllStarzGameState,
    onLaunchChallenge: (String) -> Unit,
    onPublishPost: (String, String, String) -> Unit
) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Challenges viraux lancés : ${gameState.viralChallengesCount}", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text("Transforme tes singles en tendances mondiales AllTok.", color = p.textMuted, fontSize = 12.sp)
        }
    }
    if (gameState.songs.isEmpty()) {
        Text("Enregistre un single au Studio pour lancer un challenge viral.", color = p.textMuted, fontSize = 12.5.sp)
    } else {
        gameState.songs.take(8).forEach { s ->
            LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Score viral : ${s.viralScore}/100", color = p.accentSky, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.accentPrimary)
                            .clickable {
                                onLaunchChallenge(s.id)
                                onPublishPost("alltok", "Challenge officiel sur ${s.title} 🔥", "#AllTokChallenge")
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Lancer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlltifyAppContent(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onPitchPlaylist: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(gameState.artist.stageName, color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("${Lot1Catalog.formatCompactNumber(gameState.artist.monthlyListeners)} auditeurs mensuels · ${Lot1Catalog.formatCompactNumber(gameState.artist.totalStreams)} streams", color = p.accentEmerald, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }
    Text("Playlists éditoriales", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.playlists.forEach { pl ->
        val pitched = pl.id in gameState.pitchedPlaylistIds
        LiquidGlassSubtleCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            priority = pitched,
            onClick = { if (!pitched) onPitchPlaylist(pl.id) },
            contentPadding = PaddingValues(13.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pl.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Qualité min ${pl.minQuality} · Boost +${pl.boostPct}%", color = p.textMuted, fontSize = 11.sp)
                }
                Text(if (pitched) "PITCHÉ" else "PITCHER", color = if (pitched) p.accentEmerald else p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun AllFinanceAppContent(gameState: AllStarzGameState) {
    val p = LocalStarzPalette.current
    LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Solde disponible", color = p.textMuted, fontSize = 12.sp)
            Text(Lot1Catalog.formatCurrencyEuro(gameState.artist.cash), color = p.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Revenus : +${Lot1Catalog.formatCurrencyEuro(gameState.artist.totalRevenue)}", color = p.accentEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Dépenses : -${Lot1Catalog.formatCurrencyEuro(gameState.artist.totalExpenses)}", color = p.accentRose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Text("Grand livre (${gameState.finances.size})", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    gameState.finances.take(25).forEach { f ->
        LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(f.label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("S${f.week} · ${f.category}", color = p.textMuted, fontSize = 10.5.sp)
                }
                Text(
                    "${if (f.amount >= 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(f.amount)}",
                    color = if (f.amount >= 0) p.accentEmerald else p.accentRose,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun AllPressAppContent(gameState: AllStarzGameState) {
    val p = LocalStarzPalette.current
    if (gameState.streamNews.isEmpty()) {
        Text("Aucune dépêche de presse pour l'instant.", color = p.textMuted, fontSize = 13.sp)
    }
    gameState.streamNews.forEach { n ->
        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(n.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text(n.dateLabel, color = p.textMuted, fontSize = 10.5.sp)
                }
                Text(n.detail, color = p.textSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AllRadioAppContent(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onPitchRadio: (String, String) -> Unit
) {
    val p = LocalStarzPalette.current
    val bestSong = gameState.songs.firstOrNull { it.released } ?: gameState.songs.firstOrNull()
    Text(
        if (bestSong != null) "Titre sélectionné : ${bestSong.title}" else "Enregistre un single au Studio pour pitcher les radios.",
        color = p.textSecondary,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold
    )
    catalogs.appsCatalog.radioStations.forEach { st ->
        LiquidGlassSubtleCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            onClick = { if (bestSong != null) onPitchRadio(st.id, bestSong.id) },
            contentPadding = PaddingValues(13.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(st.color, p.accentAmber)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(st.code, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${st.name} · ${st.city}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${st.genre} · Portée ${Lot1Catalog.formatCompactNumber(st.reach)}", color = p.textMuted, fontSize = 11.sp)
                }
                Text(Lot1Catalog.formatCurrencyEuro(st.fee), color = p.accentSky, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun AllAwardsAppContent(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onEnterAward: (String, String) -> Unit
) {
    val p = LocalStarzPalette.current
    Text("Trophées remportés : ${gameState.awardWins.count { it.won }}", color = p.accentAmber, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.awardCeremonies.forEach { awd ->
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${awd.shortName} · ${awd.name}", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("${awd.date} · ${awd.city} · Prestige ${awd.prestige}", color = p.textMuted, fontSize = 11.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    awd.categories.forEach { cat ->
                        val won = gameState.awardWins.any { it.ceremonyId == awd.id && it.categoryName == cat.name && it.won }
                        LiquidGlassSubtleCard(
                            cornerRadius = 999.dp,
                            priority = won,
                            onClick = { onEnterAward(awd.id, cat.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(if (won) "🏆 ${cat.name}" else cat.name, color = p.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllDealsAndIndustryContent(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onSignDeal: (String) -> Unit,
    onAcceptJob: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    Text("Marketplace Deals (${catalogs.appsCatalog.dealMarketplace.size})", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.dealMarketplace.forEach { d ->
        val signed = d.id in gameState.signedDealIds
        LiquidGlassSubtleCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            priority = signed,
            onClick = { if (!signed) onSignDeal(d.id) },
            contentPadding = PaddingValues(13.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("${d.partner} · ${d.title}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text(d.obligations, color = p.textMuted, fontSize = 10.5.sp, maxLines = 2)
                }
                Text(
                    if (signed) "SIGNÉ" else "+${Lot1Catalog.formatCurrencyEuro(d.baseAmount)}",
                    color = if (signed) p.accentEmerald else p.accentPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    Text("Opportunités Industrie", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.jobs.forEach { job ->
        val done = job.id in gameState.completedJobIds
        LiquidGlassSubtleCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            priority = done,
            onClick = { if (!done) onAcceptJob(job.id) },
            contentPadding = PaddingValues(13.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(job.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${job.company} · ${job.location}", color = p.textMuted, fontSize = 11.sp)
                }
                Text(
                    if (done) "VALIDÉ" else "+${Lot1Catalog.formatCurrencyEuro(job.budget)}",
                    color = p.accentEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun StarzBrandsContent(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onSignBrand: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    var sector by remember { mutableStateOf("Tous") }
    val sectors = listOf("Tous", "Mode", "Luxe", "Beauté", "Technologie", "Sport")
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        sectors.forEach { s ->
            LiquidGlassSubtleCard(
                cornerRadius = 999.dp,
                priority = sector == s,
                onClick = { sector = s },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(s, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    catalogs.appsCatalog.brands.filter { sector == "Tous" || it.sector == sector }.forEach { b ->
        val signed = b.id in gameState.signedBrandIds
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            highlighted = signed,
            onClick = { if (!signed) onSignBrand(b.id) },
            contentPadding = PaddingValues(13.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(parseHexColor(b.accent, p.accentPrimary)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(b.code, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(b.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${b.sector} · Min Notoriété ${b.minFame}", color = p.textMuted, fontSize = 10.5.sp)
                }
                Text(
                    if (signed) "AMBASSADEUR" else "+${Lot1Catalog.formatCurrencyEuro(b.budget)}",
                    color = if (signed) p.accentEmerald else p.accentSky,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun AllForbesContent(gameState: AllStarzGameState, catalogs: LoadedAllStarzCatalogs) {
    val p = LocalStarzPalette.current
    val playerNetWorth = gameState.artist.cash + (gameState.songs.sumOf { it.totalStreams } / 50L) + gameState.empire.labelValue
    LiquidGlassCard(cornerRadius = 22.dp, highlighted = true, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Ton patrimoine estimé · ${gameState.artist.stageName}", color = p.textMuted, fontSize = 11.5.sp)
            Text(Lot1Catalog.formatCurrencyEuro(playerNetWorth), color = p.accentAmber, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
    Text("Classement Fortune", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.forbesPeople.forEachIndexed { idx, fp ->
        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("#${idx + 1} · ${fp.name}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(fp.role, color = p.textMuted, fontSize = 10.5.sp)
                }
                Text(Lot1Catalog.formatCompactNumber(fp.netWorth) + " €", color = p.accentAmber, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
    Text("Articles", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.forbesArticles.forEach { art ->
        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${art.tag} · ${art.title}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text(art.summary, color = p.textSecondary, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun SnapStarzContent(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    onPostSnap: (caption: String, filterId: String, sticker: String) -> Unit
) {
    val p = LocalStarzPalette.current
    var caption by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("neon") }
    var sticker by remember { mutableStateOf("🔥") }

    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Nouvelle Story Snap Starz", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
            LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(10.dp)) {
                BasicTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(p.accentPrimary),
                    decorationBox = { inner ->
                        if (caption.isEmpty()) Text("Légende de ta story…", color = p.textMuted, fontSize = 12.sp)
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("none", "bw", "vintage", "neon", "warm", "cool").forEach { f ->
                    LiquidGlassSubtleCard(
                        cornerRadius = 999.dp,
                        priority = filter == f,
                        onClick = { filter = f },
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(f.uppercase(), color = p.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("🔥", "🎤", "💿", "✨", "👑", "🎧", "🏆", "💜").forEach { st ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (sticker == st) p.accentPrimary.copy(alpha = 0.4f) else p.glassSubtleBg)
                            .clickable { sticker = st },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(st, fontSize = 16.sp)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.accentPrimary)
                    .clickable {
                        onPostSnap(caption.ifBlank { "Backstage studio !" }, filter, sticker)
                        caption = ""
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Publier la story", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    if (gameState.snapStories.isNotEmpty()) {
        Text("Tes stories", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        gameState.snapStories.take(8).forEach { st ->
            LiquidGlassSubtleCard(cornerRadius = 16.dp, contentPadding = PaddingValues(12.dp)) {
                Text("${st.sticker}  ${st.caption} · ${st.views} vues (${st.filterId})", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    Text("Discover", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    catalogs.appsCatalog.snapDiscover.forEach { d ->
        LiquidGlassSubtleCard(cornerRadius = 18.dp, contentPadding = PaddingValues(13.dp)) {
            Column {
                Text("${d.tag} · ${d.title}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("${d.channel} · ${d.views} vues", color = p.textMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun AllGptContent(gameState: AllStarzGameState) {
    val p = LocalStarzPalette.current
    var prompt by remember { mutableStateOf("") }
    var lastAnswer by remember(gameState.artist.dayOffset) {
        mutableStateOf(ChatAiEngine.buildAllGptAnswer("bilan", gameState))
    }

    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Text(lastAnswer, color = p.textPrimary, fontSize = 13.sp, lineHeight = 19.sp)
    }

    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf("Comment gagner plus d'argent ?", "Comment entrer dans le Top Charts ?", "Gérer un bad buzz").forEach { q ->
            LiquidGlassSubtleCard(
                cornerRadius = 999.dp,
                onClick = { lastAnswer = ChatAiEngine.buildAllGptAnswer(q, gameState) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(q, color = p.accentSky, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        LiquidGlassSubtleCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
            BasicTextField(
                value = prompt,
                onValueChange = { prompt = it },
                singleLine = true,
                textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(p.accentPrimary),
                decorationBox = { inner ->
                    if (prompt.isEmpty()) Text("Pose une question stratégie…", color = p.textMuted, fontSize = 12.sp)
                    inner()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(p.accentPrimary)
                .clickable {
                    if (prompt.isNotBlank()) {
                        lastAnswer = ChatAiEngine.buildAllGptAnswer(prompt, gameState)
                        prompt = ""
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            StarzIcon("send", Color.White, size = 18.dp, strokeWidthDp = 2.2f)
        }
    }
}
