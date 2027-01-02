package com.allstarz.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.data.WorldCitySeed
import com.allstarz.app.core.data.WorldVenueSeed
import com.allstarz.app.core.design.LiquidGlassCard
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.design.StarzIcon
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.network.FirebaseConnectionStatus
import com.allstarz.app.ui.charts.AllChartsScreen
import com.allstarz.app.ui.charts.AllStageApp
import com.allstarz.app.ui.charts.AllTicketApp
import com.allstarz.app.ui.home.CoachingAndMissionsModal
import com.allstarz.app.ui.lot1.Lot1UiState

private enum class AppLauncherCategory(val title: String) {
    SOCIAL("Réseaux sociaux"),
    MUSIC("Musique et streaming"),
    CAREER("Carrière et argent")
}

private data class StarzMiniApp(
    val id: String,
    val label: String,
    val keywords: String,
    val category: AppLauncherCategory
)

/**
 * Complete ALL STARZ 2.1.3 Native Smartphone Launcher Catalog — 22 Apps in 3 Categories
 * matching the dark Liquid Glass 4-column launcher layout.
 */
private val ALL_INTERNAL_APPS = listOf(
    // Réseaux sociaux
    StarzMiniApp("allgram", "AllGram", "feed stories photo social", AppLauncherCategory.SOCIAL),
    StarzMiniApp("allx", "AllX", "actus tendances posts microblog", AppLauncherCategory.SOCIAL),
    StarzMiniApp("alltok", "AllTok", "vidéos viralité shorts", AppLauncherCategory.SOCIAL),
    StarzMiniApp("alltub", "AllTub", "clips lives vidéo youtube", AppLauncherCategory.SOCIAL),
    StarzMiniApp("snap", "Snap Starz", "caméra stories filtres", AppLauncherCategory.SOCIAL),
    StarzMiniApp("allwhats", "AllWhats", "messages chat appels", AppLauncherCategory.SOCIAL),
    StarzMiniApp("allcord", "AllCord", "serveurs salons pro communauté", AppLauncherCategory.SOCIAL),
    // Musique et streaming
    StarzMiniApp("alltify", "Alltify", "streaming playlists singles albums", AppLauncherCategory.MUSIC),
    StarzMiniApp("allradio", "AllRadio", "radios fm direct promo", AppLauncherCategory.MUSIC),
    StarzMiniApp("allfeat", "AllFeat", "featuring collab duo artistes studio", AppLauncherCategory.MUSIC),
    StarzMiniApp("allcharts_nav", "AllCharts", "classements tops charts", AppLauncherCategory.MUSIC),
    StarzMiniApp("allstage_nav", "All Stage", "scène 3d concerts scénographie", AppLauncherCategory.MUSIC),
    // Carrière et argent
    StarzMiniApp("allticket_nav", "All Ticket", "tournées billetterie concerts", AppLauncherCategory.CAREER),
    StarzMiniApp("allbank", "AllFinance", "banque argent revenus graphiques", AppLauncherCategory.CAREER),
    StarzMiniApp("alldeals", "AllDeals", "offres contrats négociation", AppLauncherCategory.CAREER),
    StarzMiniApp("brands", "Starz Brands", "marques drops mode", AppLauncherCategory.CAREER),
    StarzMiniApp("starzmerch", "StarzMerch", "merchandising vêtements hoodie vinyle boutique", AppLauncherCategory.CAREER),
    StarzMiniApp("starzluxe", "StarzLuxe", "luxe immobilier voitures montres jets lifestyle", AppLauncherCategory.CAREER),
    StarzMiniApp("starzagency", "StarzAgency", "agence management staff producteur agent", AppLauncherCategory.CAREER),
    StarzMiniApp("forbes", "All Forbes", "classement fortune richesse", AppLauncherCategory.CAREER),
    StarzMiniApp("allindustry", "AllIndustry", "labels pros marché emploi", AppLauncherCategory.CAREER),
    StarzMiniApp("allawards", "AllAwards", "gala trophées votes prix", AppLauncherCategory.CAREER),
    StarzMiniApp("igoogle", "iGoogle", "recherche globale web", AppLauncherCategory.CAREER),
    StarzMiniApp("allgpt", "All GPT", "conseiller ia assistant", AppLauncherCategory.CAREER),
    StarzMiniApp("allpress", "AllPress", "magazine presse actu articles", AppLauncherCategory.CAREER),
    StarzMiniApp("alldrama", "AllDrama", "crises réputation scandales", AppLauncherCategory.CAREER)
)

@Composable
fun AppsEcosystemScreen(
    gameState: AllStarzGameState,
    catalogs: LoadedAllStarzCatalogs,
    lot1State: Lot1UiState = Lot1UiState(),
    initialAppId: String? = null,
    isOnline: Boolean = false,
    connectionStatus: FirebaseConnectionStatus = if (isOnline) FirebaseConnectionStatus.ONLINE else FirebaseConnectionStatus.OFFLINE,
    onEnsureOnline: () -> Unit = {},
    pendingSyncCount: Int = 0,
    onImmersiveChange: (Boolean) -> Unit,
    onNavigateChatMode: (String) -> Unit = {},
    onOpenAvatar3d: () -> Unit = {},
    onPlayShow: (
        city: WorldCitySeed,
        venue: WorldVenueSeed,
        stdPrice: Int,
        premPrice: Int,
        vipPrice: Int,
        backPrice: Int,
        openerName: String,
        openerCost: Long,
        sponsorName: String,
        sponsorBonus: Long
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateStage: (StageDesignState) -> Unit = {},
    onCreateBlankStage: () -> Unit = {},
    onCreateTemplateStage: (String) -> Unit = {},
    onOpenStageProject: (String) -> Unit = {},
    onRenameStageProject: (projectId: String, newName: String) -> Unit = { _, _ -> },
    onDuplicateStageProject: (String) -> Unit = {},
    onToggleFavStageProject: (String) -> Unit = {},
    onAssociateStageTour: (projectId: String, tourId: String?) -> Unit = { _, _ -> },
    onDeleteStageProject: (String) -> Unit = {},
    onSaveTourDraft: (
        name: String,
        typeId: String,
        concept: String,
        movieTitle: String,
        hasFilm: Boolean,
        setlistIds: List<String>,
        stageTemplateId: String,
        distanceKm: Double
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onTrainSkill: (String) -> Unit = {},
    onClaimMission: (String) -> Unit = {},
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
    onSendCollab: (
        artistId: String,
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revSplit: Int,
        rightsSplit: Int,
        verses: Int,
        conditions: String,
        conceptNote: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onRespondCollab: (reqId: String, accept: Boolean, acceptCounter: Boolean) -> Unit = { _, _, _ -> },
    onConfirmCollab: (reqId: String) -> Unit = {},
    onCounterCollab: (reqId: String, fee: Long, revSplit: Int, rightsSplit: Int, verses: Int) -> Unit = { _, _, _, _, _ -> },
    onCancelCollab: (reqId: String) -> Unit = {},
    onLaunchMerchDrop: (itemType: String, linkedProjectId: String, linkedProjectTitle: String, qualityTier: String, unitPrice: Long) -> Unit = { _, _, _, _, _ -> },
    onBuyLuxuryAsset: (catalogId: String) -> Unit = {},
    onSellLuxuryAsset: (ownedId: String) -> Unit = {},
    onSetPrimaryResidence: (ownedId: String) -> Unit = {},
    onSignVipLuxuryBrand: (vipId: String) -> Unit = {},
    onRecruitAgencyStaff: (candidateId: String) -> Unit = {},
    onPromoteAgencyStaff: (roleId: String) -> Unit = {},
    onFireAgencyStaff: (roleId: String) -> Unit = {},
    onRefreshAgencyCandidates: () -> Unit = {},
    onOpenDramaModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStarzPalette.current
    var activeAppId by remember(initialAppId) { mutableStateOf(initialAppId) }
    var search by remember { mutableStateOf("") }
    var showSkillsModal by remember { mutableStateOf(false) }
    var showSuccessModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onEnsureOnline()
    }

    LaunchedEffect(activeAppId) {
        onImmersiveChange(activeAppId != null)
    }

    val openAppAction: (String) -> Unit = { id ->
        when (id) {
            "alldrama" -> onOpenDramaModal()
            "allwhats" -> onNavigateChatMode("allwhats")
            "allcord" -> onNavigateChatMode("allcord")
            else -> activeAppId = id
        }
    }

    val unreadChat = remember(gameState.chatThreads) {
        gameState.chatThreads.sumOf { it.unreadCount }
    }
    val unreadSocial = remember(gameState.notifications) {
        gameState.notifications.count { !it.read && it.category in listOf("social", "beef", "drama") }
    }
    val pendingFeatInvites = remember(gameState.collabRequests) {
        gameState.collabRequests.count { it.direction == "incoming" && it.status == "incoming_pending" }
    }
    val hasActiveDrama = gameState.dramaEngine.activeMajor != null || gameState.dramaEngine.activeMinor != null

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
                // Header: "Apps" + discreet network status pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Apps",
                        color = p.textPrimary,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    val statusColor = when (connectionStatus) {
                        FirebaseConnectionStatus.ONLINE -> Color(0xFF22C55E)
                        FirebaseConnectionStatus.CONNECTING -> Color(0xFFF59E0B)
                        FirebaseConnectionStatus.OFFLINE -> Color(0xFFEF4444)
                    }
                    val statusLabel = when (connectionStatus) {
                        FirebaseConnectionStatus.ONLINE -> "En ligne"
                        FirebaseConnectionStatus.CONNECTING -> "Connexion..."
                        FirebaseConnectionStatus.OFFLINE -> "Hors-ligne"
                    }
                    val statusBorderColor = when (connectionStatus) {
                        FirebaseConnectionStatus.ONLINE -> statusColor.copy(alpha = 0.38f)
                        FirebaseConnectionStatus.CONNECTING -> statusColor.copy(alpha = 0.42f)
                        FirebaseConnectionStatus.OFFLINE -> statusColor.copy(alpha = 0.35f)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.glassSubtleBg)
                            .border(
                                1.dp,
                                statusBorderColor,
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (connectionStatus != FirebaseConnectionStatus.OFFLINE) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(statusColor.copy(alpha = 0.28f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                        }
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Search Pill ("Recherche") + 2 Circular Shortcuts (Trophy -> AllAwards, Plane -> AllTicket)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.glassSubtleBg)
                            .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (search.isEmpty()) {
                                Text(
                                    text = "Recherche",
                                    color = p.textMuted,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            BasicTextField(
                                value = search,
                                onValueChange = { if (it.length <= 40) search = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = p.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(p.accentPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (search.isNotEmpty()) {
                            StarzIcon(
                                name = "close",
                                tint = p.textMuted,
                                size = 15.dp,
                                modifier = Modifier.clickable { search = "" }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(p.glassSubtleBg)
                            .border(1.dp, p.glassBorder, CircleShape)
                            .clickable { activeAppId = "allawards" },
                        contentAlignment = Alignment.Center
                    ) {
                        ShortcutTrophyBadge(modifier = Modifier.size(24.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(p.glassSubtleBg)
                            .border(1.dp, p.glassBorder, CircleShape)
                            .clickable { activeAppId = "allticket_nav" },
                        contentAlignment = Alignment.Center
                    ) {
                        ShortcutPlaneBadge(modifier = Modifier.size(23.dp))
                    }
                }

                // Quick Pills Row: Compétences & Succès (opening in-Apps modals)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Compétences" to { showSkillsModal = true },
                        "Succès" to { showSuccessModal = true }
                    ).forEach { (pillLabel, onPillClick) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.glassSubtleBg)
                                .border(1.dp, p.glassBorder, RoundedCornerShape(999.dp))
                                .clickable { onPillClick() }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pillLabel,
                                color = p.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Categorized 4-Column Smartphone Launcher Grid (or Search Results)
                val q = search.trim()
                if (q.isNotEmpty()) {
                    val matches = ALL_INTERNAL_APPS.filter {
                        it.label.contains(q, ignoreCase = true) ||
                            it.id.contains(q, ignoreCase = true) ||
                            it.keywords.contains(q, ignoreCase = true)
                    }
                    if (matches.isEmpty()) {
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = "Aucune application trouvée pour « $q ».",
                                color = p.textMuted,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text(
                            text = "Résultats (${matches.size})",
                            color = p.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        )
                        AppsLauncherTileGrid(
                            apps = matches,
                            unreadChat = unreadChat,
                            unreadSocial = unreadSocial,
                            pendingFeatInvites = pendingFeatInvites,
                            hasActiveDrama = hasActiveDrama,
                            onOpenApp = openAppAction
                        )
                    }
                } else {
                    AppLauncherCategory.entries.forEach { cat ->
                        val catApps = ALL_INTERNAL_APPS.filter { it.category == cat }
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(
                                text = cat.title,
                                color = p.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp
                            )
                            AppsLauncherTileGrid(
                                apps = catApps,
                                unreadChat = unreadChat,
                                unreadSocial = unreadSocial,
                                pendingFeatInvites = pendingFeatInvites,
                                hasActiveDrama = hasActiveDrama,
                                onOpenApp = openAppAction
                            )
                        }
                    }
                }
            }
        }

        if (showSkillsModal) {
            CoachingAndMissionsModal(
                artist = lot1State.artist,
                missions = lot1State.missions,
                onTrainSkill = onTrainSkill,
                onClaimMission = onClaimMission,
                onDismiss = { showSkillsModal = false }
            )
        }

        if (showSuccessModal) {
            AchievementsSuccessModal(
                gameState = gameState,
                lot1State = lot1State,
                onOpenAwards = { activeAppId = "allawards" },
                onDismiss = { showSuccessModal = false }
            )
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
            "allcharts_nav", "allcharts" -> AllChartsScreen(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null }
            )
            "allticket_nav", "allticket" -> AllTicketApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onPlayShow = onPlayShow,
                onSaveTourDraft = onSaveTourDraft
            )
            "allstage_nav", "allstage" -> AllStageApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onUpdateStage = onUpdateStage,
                onCreateBlankStage = onCreateBlankStage,
                onCreateTemplateStage = onCreateTemplateStage,
                onOpenStageProject = onOpenStageProject,
                onRenameStageProject = onRenameStageProject,
                onDuplicateStageProject = onDuplicateStageProject,
                onToggleFavStageProject = onToggleFavStageProject,
                onAssociateStageTour = onAssociateStageTour,
                onDeleteStageProject = onDeleteStageProject,
                onUseInAllTicket = { activeAppId = "allticket_nav" }
            )
            "igoogle" -> IGoogleApp(
                gameState = gameState,
                catalogs = catalogs,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onOpenApp = { id -> activeAppId = id },
                onOpenChartsSection = { sec ->
                    activeAppId = when (sec) {
                        "allticket" -> "allticket_nav"
                        "allstage" -> "allstage_nav"
                        else -> "allcharts_nav"
                    }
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
            "allfeat" -> AllFeatApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onSendCollab = onSendCollab,
                onRespondCollab = onRespondCollab,
                onConfirmCollab = onConfirmCollab,
                onCounterCollab = onCounterCollab,
                onCancelCollab = onCancelCollab
            )
            "starzmerch" -> StarzMerchApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onLaunchMerchDrop = onLaunchMerchDrop
            )
            "starzluxe" -> StarzLuxeApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onBuyAsset = onBuyLuxuryAsset,
                onSellAsset = onSellLuxuryAsset,
                onSetPrimaryResidence = onSetPrimaryResidence,
                onSignVipBrand = onSignVipLuxuryBrand
            )
            "starzagency" -> StarzAgencyApp(
                gameState = gameState,
                isOnline = isOnline,
                onBack = { activeAppId = null },
                onRecruitStaff = onRecruitAgencyStaff,
                onPromoteStaff = onPromoteAgencyStaff,
                onFireStaff = onFireAgencyStaff,
                onRefreshCandidates = onRefreshAgencyCandidates
            )
            else -> activeAppId = null
        }
    }
}

@Composable
private fun AppsLauncherTileGrid(
    apps: List<StarzMiniApp>,
    unreadChat: Int,
    unreadSocial: Int,
    pendingFeatInvites: Int,
    hasActiveDrama: Boolean,
    onOpenApp: (String) -> Unit
) {
    val p = LocalStarzPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        apps.chunked(4).forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowApps.forEach { app ->
                    val badgeCount = when (app.id) {
                        "allwhats", "allcord" -> unreadChat
                        "allgram", "allx" -> unreadSocial
                        "allfeat" -> pendingFeatInvites
                        "alldrama" -> if (hasActiveDrama) 1 else 0
                        else -> 0
                    }
                    val isCrisisAlert = app.id == "alldrama" && hasActiveDrama

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onOpenApp(app.id) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(p.glassSubtleBg)
                                    .border(
                                        width = if (isCrisisAlert) 1.5.dp else 1.dp,
                                        color = if (isCrisisAlert) p.accentRose else p.glassBorder,
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(4.dp)
                            ) {
                                StarzAppTileBadge(
                                    appId = app.id,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }

                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-3).dp)
                                        .clip(CircleShape)
                                        .background(p.accentRose)
                                        .border(1.5.dp, p.bgPage, CircleShape)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isCrisisAlert) "!" else if (badgeCount > 9) "9+" else "$badgeCount",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Text(
                            text = app.label,
                            color = if (isCrisisAlert) p.accentRose else p.textSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(4 - rowApps.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
