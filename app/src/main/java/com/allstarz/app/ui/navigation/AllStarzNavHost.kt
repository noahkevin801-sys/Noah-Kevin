package com.allstarz.app.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.allstarz.app.core.design.LiquidGlassBackground
import com.allstarz.app.core.design.LocalStarzPalette
import com.allstarz.app.core.engine.DramaEngine
import com.allstarz.app.ui.apps.AppsEcosystemScreen
import com.allstarz.app.ui.charts.AllChartsScreen
import com.allstarz.app.ui.chat.ChatScreen
import com.allstarz.app.ui.core.AllStarzCoreViewModel
import com.allstarz.app.ui.home.AccueilScreen
import com.allstarz.app.ui.home.AllDramaCrisisModal
import com.allstarz.app.ui.lot1.Lot1UiState
import com.allstarz.app.ui.onboarding.OnboardingLot1Screen
import com.allstarz.app.ui.settings.ThemeSettingsPreviewScreen
import com.allstarz.app.ui.studio.StudioScreen

/**
 * Root navigation shell connecting ALL 5 LOTS (100% Native Kotlin + Jetpack Compose):
 * - LOT 1: Liquid Glass / Dark Premium theme, Onboarding, Accueil Dashboard, 2-island Floating Dock
 * - LOT 2: Room DB, world-state.json, EmpireEngine, IndustryBus, AllDrama 1.1 Modal, Firebase RTDB
 * - LOT 3: Complete Studio 2.1.3 (Singles/Albums wizards, stats, studios/producers, promo)
 * - LOT 4: Weighted Charts (14 charts), AllTicket/Tournées (241 cities / 51 venues), AllStage (54 elements)
 * - LOT 5: 14 Internal Smartphone Apps + Contextual Messaging / Chat AI
 */
@Composable
fun AllStarzRootShell(
    state: Lot1UiState,
    viewModel: AllStarzCoreViewModel
) {
    val p = LocalStarzPalette.current
    val gameState by viewModel.gameState.collectAsState()
    val catalogs by viewModel.catalogs.collectAsState()
    val isOnline by viewModel.isFirebaseConnected.collectAsState()
    val connectionStatus by viewModel.firebaseConnectionStatus.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()

    var currentRoute by remember { mutableStateOf(AllStarzRoute.ACCUEIL) }
    var lastQuickAppHint by remember { mutableStateOf<String?>(null) }
    var chatInitialMode by remember { mutableStateOf("allwhats") }
    var settingsInitialSection by remember { mutableStateOf("profil") }
    var showDramaModal by remember { mutableStateOf(false) }

    var studioImmersive by remember { mutableStateOf(false) }
    var appsImmersive by remember { mutableStateOf(false) }
    var chatImmersive by remember { mutableStateOf(false) }

    val hasActiveDrama = gameState.dramaEngine.activeMajor != null || gameState.dramaEngine.activeMinor != null
    val hideGlobalDock = shouldHideGlobalNav(
        route = currentRoute.route,
        activeStudioEditorOpen = currentRoute == AllStarzRoute.MUSIC && studioImmersive,
        activeImmersiveApp = (currentRoute == AllStarzRoute.APPS && appsImmersive) ||
            (currentRoute == AllStarzRoute.CHAT && chatImmersive)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgPage)
    ) {
        if (!state.isHydrated) {
            LiquidGlassBackground {
                Box(modifier = Modifier.fillMaxSize())
            }
            return@Box
        }

        if (!state.hasStartedCareer) {
            LiquidGlassBackground {
                OnboardingLot1Screen(
                    onStartCareer = { name, genre, origin, avatar, difficulty ->
                        viewModel.startCareer(name, genre, origin, avatar, difficulty)
                    }
                )
            }
            return@Box
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "allstarz_route_transition",
                modifier = Modifier.fillMaxSize()
            ) { route ->
                LiquidGlassBackground(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(p.bgPage)
                ) {
                    when (route) {
                        AllStarzRoute.ACCUEIL -> AccueilScreen(
                            state = state,
                            onAdvanceTime = viewModel::advanceTime,
                            onTrainSkill = viewModel::trainSkill,
                            onClaimMission = viewModel::claimMission,
                            onSelectAvatar = viewModel::setAvatarUrl,
                            onDismissTimeSummary = viewModel::dismissTimeTransition,
                            onClearFeedback = viewModel::clearFeedback,
                            onNavigateTab = { target ->
                                lastQuickAppHint = null
                                currentRoute = target
                            },
                            onOpenQuickApp = { appId ->
                                if (appId == "alldrama") {
                                    showDramaModal = true
                                } else {
                                    lastQuickAppHint = appId
                                    currentRoute = AllStarzRoute.APPS
                                }
                            },
                            onOpenDrama = { showDramaModal = true },
                            hasActiveDrama = hasActiveDrama
                        )

                        AllStarzRoute.MUSIC -> StudioScreen(
                            gameState = gameState,
                            catalogs = catalogs,
                            onImmersiveChange = { studioImmersive = it },
                            onCreateSingle = viewModel::studioCreateSingle,
                            onRecordWrittenSingle = viewModel::studioRecordWrittenSingle,
                            onToggleReserveForAlbum = viewModel::studioToggleReserveForAlbum,
                            onCreateAlbum = viewModel::studioCreateAlbum,
                            onReleaseSingle = viewModel::studioReleaseSingle,
                            onUpgradeMixMaster = viewModel::studioUpgradeMixMaster,
                            onShootVideo = viewModel::studioShootVideo,
                            onLaunchPromo = viewModel::studioLaunchPromo,
                            onPitchRadio = viewModel::appPitchRadio,
                            onSelectOrBuyStudio = viewModel::studioSelectOrBuyStudio,
                            onBuyEquipment = viewModel::studioBuyEquipment,
                            onSelectProducer = viewModel::studioSelectProducer,
                            onEnsureCollabsSeeded = viewModel::studioEnsureCollabsSeeded,
                            onSendCollab = viewModel::studioSendCollab,
                            onRespondCollab = viewModel::studioRespondCollab,
                            onConfirmCollab = viewModel::studioConfirmCollab,
                            onCounterCollab = viewModel::studioCounterCollab,
                            onCancelCollab = viewModel::studioCancelCollab
                        )

                        AllStarzRoute.CHARTS -> AllChartsScreen(
                            gameState = gameState,
                            isOnline = isOnline
                        )

                        AllStarzRoute.APPS -> AppsEcosystemScreen(
                            gameState = gameState,
                            catalogs = catalogs,
                            lot1State = state,
                            initialAppId = lastQuickAppHint,
                            isOnline = isOnline,
                            connectionStatus = connectionStatus,
                            onEnsureOnline = viewModel::ensureFirebaseOnline,
                            pendingSyncCount = pendingSyncCount,
                            onImmersiveChange = { appsImmersive = it },
                            onNavigateChatMode = { mode ->
                                appsImmersive = false
                                lastQuickAppHint = null
                                chatInitialMode = mode
                                currentRoute = AllStarzRoute.CHAT
                            },
                            onOpenAvatar3d = {
                                appsImmersive = false
                                lastQuickAppHint = null
                                settingsInitialSection = "profil"
                                currentRoute = AllStarzRoute.SETTINGS
                            },
                            onPlayShow = viewModel::tourPlayShow,
                            onUpdateStage = viewModel::stageUpdateDesign,
                            onCreateBlankStage = viewModel::stageCreateBlank,
                            onCreateTemplateStage = viewModel::stageCreateFromTemplate,
                            onOpenStageProject = viewModel::stageOpenProject,
                            onRenameStageProject = viewModel::stageRenameProject,
                            onDuplicateStageProject = viewModel::stageDuplicateProject,
                            onToggleFavStageProject = viewModel::stageToggleFavoriteProject,
                            onAssociateStageTour = viewModel::stageAssociateTour,
                            onDeleteStageProject = viewModel::stageDeleteProject,
                            onSaveTourDraft = viewModel::tourSaveDraft,
                            onTrainSkill = viewModel::trainSkill,
                            onClaimMission = viewModel::claimMission,
                            onPublishPost = viewModel::appPublishPost,
                            onToggleLikePost = viewModel::appToggleLikePost,
                            onToggleRepost = viewModel::appToggleRepost,
                            onToggleBookmarkPost = viewModel::appToggleBookmarkPost,
                            onAddComment = viewModel::appAddComment,
                            onPostGramStory = viewModel::appPostGramStory,
                            onToggleFollow = viewModel::appToggleFollow,
                            onToggleAllXSubscribe = viewModel::appToggleAllXSubscribe,
                            onUpdateBio = viewModel::appUpdateBio,
                            onLaunchViralChallenge = viewModel::appLaunchViralChallenge,
                            onPublishTokVideo = viewModel::appPublishTokVideo,
                            onPitchPlaylist = viewModel::appPitchPlaylist,
                            onToggleFavoriteSong = viewModel::appToggleFavoriteSong,
                            onCreatePlaylist = viewModel::appCreatePlaylist,
                            onDeletePlaylist = viewModel::appDeletePlaylist,
                            onAddSongToPlaylist = viewModel::appAddSongToPlaylist,
                            onPitchRadio = viewModel::appPitchRadio,
                            onEnterAward = viewModel::appEnterAward,
                            onVoteAward = viewModel::appVoteAward,
                            onSignDeal = viewModel::appSignDeal,
                            onCounterOfferDeal = viewModel::appCounterOfferDeal,
                            onRefuseDeal = viewModel::appRefuseDeal,
                            onSignBrand = viewModel::appSignBrand,
                            onCreateOwnedBrand = viewModel::appCreateOwnedBrand,
                            onAddBrandCollection = viewModel::appAddBrandCollection,
                            onLaunchBrandCampaign = viewModel::appLaunchBrandCampaign,
                            onAcceptJob = viewModel::appAcceptJob,
                            onToggleSaveArticle = viewModel::appToggleSaveArticle,
                            onMarkArticleRead = viewModel::appMarkArticleRead,
                            onPostSnap = viewModel::appPostSnap,
                            onGptNewThread = viewModel::appGptNewThread,
                            onGptSendPrompt = viewModel::appGptSendPrompt,
                            onSendCollab = viewModel::studioSendCollab,
                            onRespondCollab = viewModel::studioRespondCollab,
                            onConfirmCollab = viewModel::studioConfirmCollab,
                            onCounterCollab = viewModel::studioCounterCollab,
                            onCancelCollab = viewModel::studioCancelCollab,
                            onLaunchMerchDrop = viewModel::appLaunchMerchDrop,
                            onBuyLuxuryAsset = viewModel::appBuyLuxuryAsset,
                            onSellLuxuryAsset = viewModel::appSellLuxuryAsset,
                            onSetPrimaryResidence = viewModel::appSetPrimaryResidence,
                            onSignVipLuxuryBrand = viewModel::appSignVipLuxuryBrand,
                            onRecruitAgencyStaff = viewModel::appRecruitAgencyStaff,
                            onPromoteAgencyStaff = viewModel::appPromoteAgencyStaff,
                            onFireAgencyStaff = viewModel::appFireAgencyStaff,
                            onRefreshAgencyCandidates = viewModel::appRefreshAgencyCandidates,
                            onOpenDramaModal = { showDramaModal = true }
                        )

                        AllStarzRoute.CHAT -> ChatScreen(
                            gameState = gameState,
                            initialMode = chatInitialMode,
                            onImmersiveChange = { chatImmersive = it },
                            onSendMessage = viewModel::chatSendMessage,
                            onSendAllCordMessage = viewModel::chatSendAllCordMessage
                        )

                        AllStarzRoute.SETTINGS -> ThemeSettingsPreviewScreen(
                            state = state,
                            gameState = gameState,
                            initialSectionTab = settingsInitialSection,
                            onSelectTheme = viewModel::setColorTheme,
                            onToggleDarkMode = viewModel::setDarkMode,
                            onSelectUiStyle = viewModel::setUiStyle,
                            onResetCareer = {
                                currentRoute = AllStarzRoute.ACCUEIL
                                viewModel.resetCareer()
                            },
                            onImportLegacyJson = viewModel::importLegacySaveJson,
                            onUpdateAvatar3d = viewModel::updateAvatar3d,
                            onUpdateGraphics = viewModel::updateGraphicsSettings,
                            onSelectLanguage = viewModel::setAppLanguage,
                            onUpdateIdentity = viewModel::updateArtistIdentity,
                            onSelectAvatarPreset = viewModel::setAvatarUrl,
                            onHirePublicist = viewModel::hirePublicist,
                            onOpenDramaModal = { showDramaModal = true },
                            onSelectDifficulty = viewModel::setDifficulty
                        )
                    }
                }
            }

            if (!hideGlobalDock) {
                AllStarzFloatingDock(
                    currentRoute = currentRoute,
                    badges = state.badges,
                    onNavigate = { target ->
                        lastQuickAppHint = null
                        if (target == AllStarzRoute.CHAT) {
                            chatInitialMode = "allwhats"
                        }
                        studioImmersive = false
                        appsImmersive = false
                        chatImmersive = false
                        currentRoute = target
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (showDramaModal) {
        AllDramaCrisisModal(
            dramaState = gameState.dramaEngine,
            commManagerHired = DramaEngine.getCommManagerProfile(gameState).hired,
            onChooseEscalation = viewModel::dramaChooseEscalation,
            onChoosePeak = viewModel::dramaChoosePeak,
            onSubmitStatement = viewModel::dramaSubmitStatement,
            onVerifyClues = viewModel::dramaVerifyClues,
            onResolveImpersonation = viewModel::dramaResolveImpersonation,
            onDismiss = { showDramaModal = false }
        )
    }
}
