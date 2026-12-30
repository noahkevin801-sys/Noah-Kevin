package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.ui.studio.parseHexColor

private data class StarzMiniApp(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: String,
    val colorHex: String
)

/**
 * Complete ALL STARZ 2.1.3 Ecosystem — ALL 17 Native Internal Applications
 * (AllCharts, AllTicket & All Stage are accessible directly from the Charts tab AND shortcuts here).
 */
private val ALL_INTERNAL_APPS = listOf(
    StarzMiniApp("alltify", "Alltify", "Streaming & playlists", "music", "#10B981"),
    StarzMiniApp("allgram", "AllGram", "Feed, stories & profil", "camera", "#EC4899"),
    StarzMiniApp("alltok", "AllTok", "Vidéos & viralité", "play", "#8B5CF6"),
    StarzMiniApp("alltub", "AllTub", "Clips & lives vidéo", "video", "#EF4444"),
    StarzMiniApp("allx", "AllX", "Actus & tendances", "megaphone", "#0EA5E9"),
    StarzMiniApp("allwhats", "AllWhats", "Messages & appels HD", "chat", "#22C55E"),
    StarzMiniApp("allcord", "AllCord", "Serveurs & salons pro", "users", "#5865F2"),
    StarzMiniApp("allticket_nav", "AllTicket", "Tournées 7 étapes", "ticket", "#F59E0B"),
    StarzMiniApp("allbank", "AllFinance", "Banque & graphiques", "wallet", "#22C55E"),
    StarzMiniApp("allpress", "AllPress", "Magazine & lecteur", "newspaper", "#6366F1"),
    StarzMiniApp("allcharts_nav", "AllCharts", "Charts & All Stage", "bar", "#A855F7"),
    StarzMiniApp("alldeals", "AllDeals", "Offres & négo", "briefcase", "#6366F1"),
    StarzMiniApp("allradio", "AllRadio", "12 radios & direct", "radio", "#F97316"),
    StarzMiniApp("allawards", "AllAwards", "Gala & votes", "trophy", "#EAB308"),
    StarzMiniApp("allindustry", "AllIndustry", "Labels, pros & marché", "building", "#06B6D4"),
    StarzMiniApp("brands", "Starz Brands", "Marques & drops", "sparkles", "#F43F5E"),
    StarzMiniApp("forbes", "All Forbes", "Classement éco", "chart", "#D97706"),
    StarzMiniApp("igoogle", "iGoogle", "Recherche globale", "search", "#3B82F6"),
    StarzMiniApp("snap", "Snap Starz", "Caméra & stories", "camera", "#FACC15"),
    StarzMiniApp("allgpt", "All GPT", "Conseiller multi-chat", "sparkles", "#38BDF8"),
    StarzMiniApp("alldrama", "AllDrama", "Crises & réputation", "bell", "#EF4444")
)

@Composable
fun AppsEcosystemScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    initialAppId: String? = null,
    isOnline: Boolean = false,
    pendingSyncCount: Int = 0,
    onImmersiveChange: (Boolean) -> Unit,
    onNavigateChartsSection: (String) -> Unit = {},
    onNavigateChatMode: (String) -> Unit = {},
    onOpenAvatar3d: () -> Unit = {},
    onPublishPost: (platform: String, text: String, hashtag: String) -> Unit,
    onToggleLikePost: (String) -> Unit = {},
    onToggleRepost: (String) -> Unit = {},
    onToggleBookmarkPost: (String) -> Unit = {},
    onAddComment: (postId: String, text: String) -> Unit = { _, _ -> },
    onPostGramStory: (caption: String) -> Unit = {},
    onToggleFollow: (handle: String) -> Unit = {},
    onToggleAllXSubscribe: () -> Unit = {},
    onUpdateBio: (String) -> Unit = {},
    onLaunchViralChallenge: (songId: String) -> Unit,
    onPublishTokVideo: (caption: String, soundTitle: String, hashtag: String) -> Unit = { _, _, _ -> },
    onPitchPlaylist: (playlistId: String) -> Unit,
    onToggleFavoriteSong: (String) -> Unit = {},
    onCreatePlaylist: (name: String, desc: String) -> Unit = { _, _ -> },
    onDeletePlaylist: (playlistId: String) -> Unit = {},
    onAddSongToPlaylist: (playlistId: String, songId: String) -> Unit = { _, _ -> },
    onPitchRadio: (stationId: String, songId: String) -> Unit,
    onEnterAward: (ceremonyId: String, categoryId: String) -> Unit,
    onVoteAward: (ceremonyId: String, categoryId: String, nomineeName: String, isPlayer: Boolean) -> Unit = { _, _, _, _ -> },
    onSignDeal: (dealId: String) -> Unit,
    onCounterOfferDeal: (dealId: String, requestedAmount: Long) -> Unit = { _, _ -> },
    onRefuseDeal: (dealId: String) -> Unit = {},
    onSignBrand: (brandId: String) -> Unit,
    onCreateOwnedBrand: (name: String, sector: String, tagline: String) -> Unit = { _, _, _ -> },
    onAddBrandCollection: (brandId: String, colName: String) -> Unit = { _, _ -> },
    onLaunchBrandCampaign: (brandName: String, channel: String, cost: Long) -> Unit = { _, _, _ -> },
    onAcceptJob: (jobId: String) -> Unit,
    onToggleSaveArticle: (String) -> Unit = {},
    onMarkArticleRead: (String) -> Unit = {},
    onPostSnap: (caption: String, filterId: String, sticker: String, mediaUri: String) -> Unit,
    onGptNewThread: (String) -> Unit = {},
    onGptSendPrompt: (threadId: String, prompt: String) -> Unit = { _, _ -> },
    onOpenDramaModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var activeAppId by remember(initialAppId) { mutableStateOf(initialAppId) }
    var search by remember { mutableStateOf("") }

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
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Écosystème Apps",
                            color = p.textPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            text = "18 applications natives + AllDrama connectées au moteur.",
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.glassSubtleBg)
                            .border(1.dp, p.glassSubtleBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) p.accentEmerald else p.textMuted)
                        )
                        Text(
                            text = if (isOnline) "En ligne" else if (pendingSyncCount > 0) "Local ($pendingSyncCount)" else "Hors-ligne",
                            color = p.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AppSearchField(search, { search = it }, "Filtrer les applications…")

                val filteredApps = ALL_INTERNAL_APPS.filter {
                    search.isBlank() || it.label.contains(search, true) || it.subtitle.contains(search, true)
                }

                filteredApps.chunked(2).forEach { pair ->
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
                                cornerRadius = 22.dp,
                                highlighted = showAlert,
                                onClick = {
                                    when (app.id) {
                                        "alldrama" -> onOpenDramaModal()
                                        "allticket_nav" -> onNavigateChartsSection("allticket")
                                        "allcharts_nav" -> onNavigateChartsSection("charts")
                                        "allwhats" -> onNavigateChatMode("allwhats")
                                        "allcord" -> onNavigateChatMode("allcord")
                                        else -> activeAppId = app.id
                                    }
                                },
                                contentPadding = PaddingValues(13.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(accent.copy(alpha = 0.22f))
                                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(13.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StarzIcon(app.icon, accent, size = 19.dp, strokeWidthDp = 2.0f)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            color = p.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (showAlert) "CRISE ACTIVE" else app.subtitle,
                                            color = if (showAlert) p.accentRose else p.textMuted,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
        when (activeAppId) {
            "alltify" -> AlltifyApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPitchPlaylist = onPitchPlaylist,
                onToggleFavoriteSong = onToggleFavoriteSong,
                onCreatePlaylist = onCreatePlaylist,
                onDeletePlaylist = onDeletePlaylist,
                onAddSongToPlaylist = onAddSongToPlaylist,
                onToggleFollowArtist = onToggleFollow
            )
            "allgram" -> AllGramApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPublishPost = onPublishPost,
                onToggleLikePost = onToggleLikePost,
                onToggleBookmarkPost = onToggleBookmarkPost,
                onAddComment = onAddComment,
                onPostGramStory = onPostGramStory,
                onToggleFollow = onToggleFollow,
                onUpdateBio = onUpdateBio,
                onOpenAvatar3d = {
                    activeAppId = null
                    onOpenAvatar3d()
                }
            )
            "alltok" -> AllTokApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onLaunchChallenge = onLaunchViralChallenge,
                onPublishVideo = onPublishTokVideo,
                onToggleLikeVideo = onToggleLikePost,
                onToggleFollow = onToggleFollow,
                onAddComment = onAddComment,
                onToggleBookmark = onToggleBookmarkPost
            )
            "alltub" -> AllTubApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPublishVideo = onPublishTokVideo,
                onToggleSubscribe = onToggleFollow
            )
            "allx" -> AllXApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPublishPost = onPublishPost,
                onToggleLikePost = onToggleLikePost,
                onToggleRepost = onToggleRepost,
                onToggleBookmarkPost = onToggleBookmarkPost,
                onAddComment = onAddComment,
                onToggleFollow = onToggleFollow,
                onToggleSubscribe = onToggleAllXSubscribe
            )
            "allbank" -> AllFinanceApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null }
            )
            "allpress" -> AllPressApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onToggleSaveArticle = onToggleSaveArticle,
                onMarkArticleRead = onMarkArticleRead
            )
            "alldeals" -> AllDealsApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onSignDeal = onSignDeal,
                onCounterOfferDeal = onCounterOfferDeal,
                onRefuseDeal = onRefuseDeal
            )
            "allradio" -> AllRadioApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPitchRadio = onPitchRadio
            )
            "allawards" -> AllAwardsApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onEnterAward = onEnterAward,
                onVoteAward = onVoteAward
            )
            "allindustry" -> AllIndustryApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onAcceptJob = onAcceptJob
            )
            "brands" -> StarzBrandsApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onSignBrand = onSignBrand,
                onCreateOwnedBrand = onCreateOwnedBrand,
                onAddBrandCollection = onAddBrandCollection,
                onLaunchBrandCampaign = onLaunchBrandCampaign
            )
            "forbes" -> AllForbesApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null }
            )
            "igoogle" -> IGoogleApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onOpenApp = { id -> activeAppId = id },
                onOpenChartsSection = { sec ->
                    activeAppId = null
                    onNavigateChartsSection(sec)
                }
            )
            "snap" -> SnapStarzApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPostSnap = onPostSnap
            )
            "allgpt" -> AllGptApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onNewThread = onGptNewThread,
                onSendPrompt = onGptSendPrompt
            )
            else -> activeAppId = null
        }
    }
}
