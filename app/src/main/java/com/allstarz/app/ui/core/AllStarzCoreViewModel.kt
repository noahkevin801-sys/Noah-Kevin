package com.allstarz.app.ui.core

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.allstarz.app.core.data.AllStarzDatabase
import com.allstarz.app.core.data.BundledCatalogsLoader
import com.allstarz.app.core.data.GameRepository
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.data.SimulationLock
import com.allstarz.app.core.data.WorldCitySeed
import com.allstarz.app.core.data.WorldVenueSeed
import com.allstarz.app.core.design.AllStarzColorTheme
import com.allstarz.app.core.design.AllStarzUiStyle
import com.allstarz.app.core.engine.AudienceEngine
import com.allstarz.app.core.engine.CareerEcosystemEngine
import com.allstarz.app.core.engine.ChatAiEngine
import com.allstarz.app.core.engine.DifficultyEngine
import com.allstarz.app.core.engine.DramaEngine
import com.allstarz.app.core.engine.EmpireEngine
import com.allstarz.app.core.engine.GlobalSimulationEngine
import com.allstarz.app.core.engine.IndustryBus
import com.allstarz.app.core.engine.MarketEngine
import com.allstarz.app.core.engine.SocialUniverseEngine
import com.allstarz.app.core.engine.StatisticsIntegrityEngine
import com.allstarz.app.core.engine.StudioEngine
import com.allstarz.app.core.engine.TourAndStageEngine
import com.allstarz.app.core.model.AllCordMessageRecord
import com.allstarz.app.core.model.AllGptMessageRecord
import com.allstarz.app.core.model.AllGptThreadRecord
import com.allstarz.app.core.model.AllGramStoryRecord
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.AllTokVideoRecord
import com.allstarz.app.core.model.AlltifyPlaylistRecord
import com.allstarz.app.core.model.ArtistSkills
import com.allstarz.app.core.model.ArtistState
import com.allstarz.app.core.model.Avatar3dConfig
import com.allstarz.app.core.model.AwardVoteRecord
import com.allstarz.app.core.model.AwardWinRecord
import com.allstarz.app.core.model.BrandCampaignRecord
import com.allstarz.app.core.model.ChatMessageRecord
import com.allstarz.app.core.model.ChatThreadRecord
import com.allstarz.app.core.model.CollabHistoryItem
import com.allstarz.app.core.model.CollabRequestRecord
import com.allstarz.app.core.model.DealNegotiationRecord
import com.allstarz.app.core.model.DifficultyLevel
import com.allstarz.app.core.model.GraphicsSettingsState
import com.allstarz.app.core.model.OwnedBrandRecord
import com.allstarz.app.core.model.RadioPitchRecord
import com.allstarz.app.core.model.RivalArtistState
import com.allstarz.app.core.model.SavedStageProject
import com.allstarz.app.core.model.SnapStoryRecord
import com.allstarz.app.core.model.SocialCommentRecord
import com.allstarz.app.core.model.SocialPostRecord
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.model.StreamNewsRecord
import com.allstarz.app.core.model.TourRecord
import com.allstarz.app.core.network.FirebaseConnectionStatus
import com.allstarz.app.core.network.FirebaseRtdbRepository
import com.allstarz.app.core.network.RemoteDmInboxItem
import com.allstarz.app.core.network.RemoteFeaturingRecord
import com.allstarz.app.ui.lot1.Lot1ArtistSkills
import com.allstarz.app.ui.lot1.Lot1ArtistState
import com.allstarz.app.ui.lot1.Lot1Catalog
import com.allstarz.app.ui.lot1.Lot1NewsItem
import com.allstarz.app.ui.lot1.Lot1NewsTarget
import com.allstarz.app.ui.lot1.Lot1NotificationBadges
import com.allstarz.app.ui.lot1.Lot1TimeDeltaSummary
import com.allstarz.app.ui.lot1.Lot1TimeTransitionState
import com.allstarz.app.ui.lot1.Lot1UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

private val Context.allStarzThemePrefs by preferencesDataStore(name = "all_starz_theme_prefs_v2")

/**
 * LOT 2 Full Core Simulation ViewModel.
 * Backs the UI with:
 * - Room Database (`AllStarzDatabase`) for full career, finance, industry bus & drama history
 * - DataStore for theme/style/dark mode
 * - Bundled `assets/data/world-state.json` seed rivals
 * - `EmpireEngine`, `DramaEngine` (AllDrama 1.1), `IndustryBus`
 * - Offline-safe `FirebaseRtdbRepository` (`all-starz-online` 13 nodes)
 * - Legacy Web JSON save importer
 */
class AllStarzCoreViewModel(application: Application) : AndroidViewModel(application) {
    private object ThemeKeys {
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val UI_STYLE = stringPreferencesKey("ui_style")
    }

    private val database = AllStarzDatabase.getInstance(application)
    private val repository = GameRepository(application, database)
    private val themePrefs = application.allStarzThemePrefs

    private val _gameState = MutableStateFlow(AllStarzGameState())
    val gameState: StateFlow<AllStarzGameState> = _gameState.asStateFlow()

    private val _catalogs = MutableStateFlow(LoadedAllStarzCatalogs())
    val catalogs: StateFlow<LoadedAllStarzCatalogs> = _catalogs.asStateFlow()

    private val _uiState = MutableStateFlow(Lot1UiState())
    val uiState: StateFlow<Lot1UiState> = _uiState.asStateFlow()

    val isFirebaseConnected: StateFlow<Boolean> = FirebaseRtdbRepository.isFirebaseConnected
    val firebaseConnected: StateFlow<Boolean> = isFirebaseConnected
    val firebaseConnectionStatus: StateFlow<FirebaseConnectionStatus> = FirebaseRtdbRepository.connectionStatus
    val pendingSyncCount: StateFlow<Int> = FirebaseRtdbRepository.pendingQueue

    fun ensureFirebaseOnline() {
        FirebaseRtdbRepository.reconnectIfNeeded(getApplication())
    }

    private var firebaseUnsubPlayers: (() -> Unit)? = null
    private var firebaseUnsubPosts: (() -> Unit)? = null
    private var firebaseUnsubFeaturings: (() -> Unit)? = null
    private var firebaseUnsubDmInbox: (() -> Unit)? = null
    private val firebaseConvUnsubs = mutableMapOf<String, () -> Unit>()

    init {
        FirebaseRtdbRepository.initializeIfAvailable(application)

        viewModelScope.launch {
            val prefs = themePrefs.data.first()
            val colorTheme = AllStarzColorTheme.fromId(prefs[ThemeKeys.COLOR_THEME])
            val uiStyle = AllStarzUiStyle.fromId(prefs[ThemeKeys.UI_STYLE])
            val darkMode = prefs[ThemeKeys.DARK_MODE] ?: true

            val loadedCatalogs = BundledCatalogsLoader.loadAll(application)
            _catalogs.value = loadedCatalogs

            val bundledRivals = repository.loadBundledWorldStateRivals()
            val catalogRivals = loadedCatalogs.appsCatalog.rivals.map { r ->
                RivalArtistState(
                    id = r.id,
                    name = r.name,
                    handle = r.handle,
                    genreId = r.genreId,
                    personality = r.personality,
                    city = r.city,
                    fame = r.fame,
                    popularity = r.popularity,
                    fans = r.fans,
                    monthlyListeners = r.monthlyListeners,
                    totalStreams = r.totalStreams
                )
            }
            val mergedRivals = (bundledRivals + catalogRivals).distinctBy { it.id }

            val defaultThreads = loadedCatalogs.appsCatalog.contacts.map { c ->
                ChatThreadRecord(
                    contactId = c.id,
                    contactName = c.name,
                    contactRole = c.role,
                    handle = c.handle,
                    archetype = c.archetype,
                    relationship = 45,
                    messages = emptyList()
                )
            }

            val defaultStage = TourAndStageEngine.applyStageTemplate("arena_mainstream", loadedCatalogs.stageCatalog)

            val (initialGame, catchupDays) = SimulationLock.mutex.withLock {
                val loaded = repository.loadGameState()
                val baseGame = SocialUniverseEngine.ensurePopulated(
                    when {
                        loaded != null -> {
                            loaded.copy(
                                rivals = if (loaded.rivals.isEmpty()) mergedRivals else loaded.rivals,
                                chatThreads = if (loaded.chatThreads.isEmpty()) defaultThreads else loaded.chatThreads,
                                stageDesign = if (loaded.stageDesign.elements.isEmpty()) defaultStage else loaded.stageDesign
                            )
                        }
                        else -> EmpireEngine.initializeEmpire(
                            AllStarzGameState(
                                playerId = "plr_${UUID.randomUUID().toString().take(8)}",
                                rivals = mergedRivals,
                                chatThreads = defaultThreads,
                                stageDesign = defaultStage
                            )
                        )
                    },
                    loadedCatalogs
                )
                val simInitialized = CareerEcosystemEngine.ensureCandidatesPopulated(
                    GlobalSimulationEngine.ensureInitialized(baseGame, loadedCatalogs)
                )
                if (simInitialized.hasStartedCareer) {
                    val (caughtUp, advanced) = GlobalSimulationEngine.applyRealTimeElapsedCatchup(
                        state = simInitialized,
                        catalogs = loadedCatalogs
                    )
                    if (advanced > 0) {
                        repository.saveGameState(caughtUp)
                    }
                    caughtUp to advanced
                } else {
                    simInitialized to 0
                }
            }

            _gameState.value = initialGame
            syncUiFromGame(
                game = initialGame,
                colorTheme = colorTheme,
                darkMode = darkMode,
                uiStyle = uiStyle,
                isHydrated = true,
                feedbackBanner = if (catchupDays > 0) "Industrie mise à jour (+$catchupDays j simulé(s) pendant ton absence)." else null
            )

            // Activate real-time multiplayer sync (leaderboards, social feed, featurings, private DMs)
            // as soon as Firebase Realtime Database `.info/connected` transitions to true.
            isFirebaseConnected.collectLatest { connected ->
                clearRealtimeSubscriptions()
                if (connected) {
                    FirebaseRtdbRepository.flushPendingCounter()
                    val snapshot = _gameState.value
                    if (snapshot.hasStartedCareer && snapshot.playerId.isNotBlank()) {
                        FirebaseRtdbRepository.syncPlayer(snapshot.playerId, snapshot.artist)
                    }
                    startRealtimeMultiplayerSync()
                }
            }
        }
    }

    private fun clearRealtimeSubscriptions() {
        firebaseUnsubPlayers?.invoke()
        firebaseUnsubPlayers = null
        firebaseUnsubPosts?.invoke()
        firebaseUnsubPosts = null
        firebaseUnsubFeaturings?.invoke()
        firebaseUnsubFeaturings = null
        firebaseUnsubDmInbox?.invoke()
        firebaseUnsubDmInbox = null
        firebaseConvUnsubs.values.forEach { it.invoke() }
        firebaseConvUnsubs.clear()
    }

    private fun startRealtimeMultiplayerSync() {
        // 1. Classements globaux (players)
        firebaseUnsubPlayers = FirebaseRtdbRepository.subscribePlayers { onlinePlayers ->
            viewModelScope.launch {
                repository.cacheOnlinePlayers(onlinePlayers)
                val cur = _gameState.value
                val mySafeId = cur.playerId.replace(Regex("[.#$\\[\\]/]"), "_")
                val remoteRivals = onlinePlayers
                    .filter { it.playerId != mySafeId && it.playerId != cur.playerId && it.stageName.isNotBlank() }
                    .map { op ->
                        val onlineId = if (op.playerId.startsWith("plr_")) op.playerId else "plr_${op.playerId}"
                        val cleanHandle = "@" + op.stageName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "artiste" }
                        RivalArtistState(
                            id = onlineId,
                            name = op.stageName,
                            handle = cleanHandle,
                            genreId = op.genre.ifBlank { "pop" },
                            personality = "en ligne",
                            city = "Global",
                            fame = op.fame.coerceIn(0, 100),
                            popularity = op.fame.coerceIn(0, 100),
                            fans = op.fans,
                            monthlyListeners = op.monthlyListeners,
                            totalStreams = op.totalStreams,
                            avatarUrl = op.avatarUrl
                        )
                    }
                if (remoteRivals.isNotEmpty()) {
                    val remoteById = remoteRivals.associateBy { it.id }
                    // Keep simulated local NPCs isolated from online player entries
                    val updatedExisting = cur.rivals.map { existing ->
                        if (existing.id.startsWith("plr_")) remoteById[existing.id] ?: existing else existing
                    }
                    val existingIds = updatedExisting.map { it.id }.toSet()
                    val mergedRivals = updatedExisting + remoteRivals.filter { it.id !in existingIds }
                    if (mergedRivals != cur.rivals) {
                        val next = cur.copy(rivals = mergedRivals)
                        _gameState.value = next
                        syncUiFromGame(next)
                    }
                }
            }
        }

        // 2. Fil d'actualité social (posts)
        firebaseUnsubPosts = FirebaseRtdbRepository.subscribePosts { remotePosts ->
            val cur = _gameState.value
            if (remotePosts.isEmpty()) return@subscribePosts
            val localById = cur.socialPosts.associateBy { it.id }
            val mergedRemote = remotePosts.map { rp ->
                val existing = localById[rp.id]
                if (existing != null) {
                    rp.copy(
                        isPlayer = existing.isPlayer,
                        dayOffset = existing.dayOffset,
                        commentItems = if (rp.commentItems.isNotEmpty()) rp.commentItems else existing.commentItems
                    )
                } else rp
            }
            val remoteIds = mergedRemote.map { it.id }.toSet()
            val mergedPosts = (mergedRemote + cur.socialPosts.filter { it.id !in remoteIds }).take(140)
            if (mergedPosts != cur.socialPosts) {
                val next = cur.copy(socialPosts = mergedPosts)
                _gameState.value = next
                syncUiFromGame(next)
            }
        }

        // 3. Demandes de featuring (featurings)
        firebaseUnsubFeaturings = FirebaseRtdbRepository.subscribeFeaturings { remoteFeats ->
            val cur = _gameState.value
            val mySafeId = cur.playerId.replace(Regex("[.#$\\[\\]/]"), "_")
            if (mySafeId.isBlank()) return@subscribeFeaturings
            val relevant = remoteFeats.filter { it.fromPlayerId == mySafeId || it.toPlayerId == mySafeId }
            if (relevant.isEmpty()) return@subscribeFeaturings

            val existingById = cur.collabRequests.associateBy { it.id }
            val mapped = relevant.map { rf ->
                mapRemoteFeaturing(rf, mySafeId, cur, existingById[rf.id])
            }
            val mappedIds = mapped.map { it.id }.toSet()
            val mergedCollabs = mapped + cur.collabRequests.filter { it.id !in mappedIds }
            if (mergedCollabs != cur.collabRequests) {
                val next = cur.copy(collabRequests = mergedCollabs)
                _gameState.value = next
                syncUiFromGame(next)
            }
        }

        // 4. Messagerie privée (dmInbox + messages)
        val pid = _gameState.value.playerId
        if (pid.isNotBlank()) {
            firebaseUnsubDmInbox = FirebaseRtdbRepository.subscribeDmInbox(pid) { inbox ->
                mergeIncomingDmInbox(inbox)
                inbox.forEach { item ->
                    if (!firebaseConvUnsubs.containsKey(item.convId)) {
                        firebaseConvUnsubs[item.convId] = FirebaseRtdbRepository.subscribeMessages(item.convId) { msgs ->
                            mergeConversationMessages(item.convId, item.fromPlayerId, item.fromName, msgs)
                        }
                    }
                }
            }
        }
    }

    private fun mapRemoteFeaturing(
        rf: RemoteFeaturingRecord,
        mySafeId: String,
        cur: AllStarzGameState,
        existing: CollabRequestRecord?
    ): CollabRequestRecord {
        val isIncoming = rf.toPlayerId == mySafeId && rf.fromPlayerId != mySafeId
        val partnerId = if (isIncoming) rf.fromPlayerId else rf.toPlayerId
        val partnerName = if (isIncoming) rf.fromArtistName else rf.toArtistName
        val partnerRival = cur.rivals.firstOrNull { it.id == partnerId }
        val normalizedStatus = when (rf.status.lowercase()) {
            "pending" -> if (isIncoming) "incoming_pending" else "sent"
            else -> rf.status.lowercase()
        }
        return existing?.copy(
            status = normalizedStatus,
            counterFee = if (rf.counterFee > 0L) rf.counterFee else existing.counterFee,
            counterRevenueSplit = if (rf.counterRevenueSplit > 0) rf.counterRevenueSplit else existing.counterRevenueSplit,
            counterRightsSplit = if (rf.counterRightsSplit > 0) rf.counterRightsSplit else existing.counterRightsSplit,
            counterVersesCount = if (rf.counterVersesCount > 0) rf.counterVersesCount else existing.counterVersesCount
        ) ?: CollabRequestRecord(
            id = rf.id,
            artistId = partnerId,
            artistName = partnerName.ifBlank { partnerRival?.name ?: "Artiste" },
            artistHandle = partnerRival?.handle ?: "@" + partnerName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "artiste" },
            artistGenre = partnerRival?.genreId ?: "pop",
            artistPopularity = partnerRival?.popularity ?: 55,
            direction = if (isIncoming) "incoming" else "outgoing",
            status = normalizedStatus,
            trackMode = rf.trackMode,
            songId = rf.songId,
            songTitle = rf.songTitle,
            feeOffer = rf.fee,
            revenueSplit = rf.revenueSplit,
            rightsSplit = rf.rightsSplit,
            versesCount = rf.versesCount,
            counterFee = rf.counterFee,
            counterRevenueSplit = rf.counterRevenueSplit,
            counterRightsSplit = rf.counterRightsSplit,
            counterVersesCount = rf.counterVersesCount,
            conditions = rf.conditions,
            conceptNote = rf.conceptNote,
            dayOffset = cur.artist.dayOffset,
            history = listOf(CollabHistoryItem("En ligne", "Synchronisé via All Starz Online"))
        )
    }

    private fun mergeIncomingDmInbox(inbox: List<RemoteDmInboxItem>) {
        if (inbox.isEmpty()) return
        val cur = _gameState.value
        val mySafeId = cur.playerId.replace(Regex("[.#$\\[\\]/]"), "_")
        var changed = false
        val threads = cur.chatThreads.toMutableList()
        inbox.forEach { item ->
            if (item.fromPlayerId == mySafeId) return@forEach
            val idx = threads.indexOfFirst { it.contactId == item.fromPlayerId }
            val incomingMsg = ChatMessageRecord(
                id = item.lastMsgId,
                senderIsPlayer = false,
                text = item.text,
                timeLabel = item.timeLabel.ifBlank { "En ligne" }
            )
            if (idx >= 0) {
                val th = threads[idx]
                if (th.messages.none { it.id == item.lastMsgId }) {
                    threads[idx] = th.copy(
                        unreadCount = th.unreadCount + 1,
                        messages = (th.messages + incomingMsg).takeLast(100)
                    )
                    changed = true
                }
            } else {
                val handle = "@" + item.fromName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "artiste" }
                threads.add(
                    0,
                    ChatThreadRecord(
                        contactId = item.fromPlayerId,
                        contactName = item.fromName,
                        contactRole = "Artiste en ligne",
                        handle = handle,
                        archetype = "online_player",
                        relationship = 55,
                        unreadCount = 1,
                        messages = listOf(incomingMsg)
                    )
                )
                changed = true
            }
        }
        if (changed) {
            val next = cur.copy(chatThreads = threads)
            _gameState.value = next
            syncUiFromGame(next)
        }
    }

    private fun mergeConversationMessages(
        convId: String,
        peerId: String,
        peerName: String,
        msgs: List<com.allstarz.app.core.network.RemotePrivateMessage>
    ) {
        if (msgs.isEmpty()) return
        val cur = _gameState.value
        val mySafeId = cur.playerId.replace(Regex("[.#$\\[\\]/]"), "_")
        val idx = cur.chatThreads.indexOfFirst { it.contactId == peerId || convId.contains(it.contactId) }
        val converted = msgs.map { rm ->
            ChatMessageRecord(
                id = rm.id,
                senderIsPlayer = rm.fromPlayerId == mySafeId,
                text = rm.text,
                timeLabel = rm.timeLabel.ifBlank { "En ligne" }
            )
        }
        val threads = cur.chatThreads.toMutableList()
        if (idx >= 0) {
            val existing = threads[idx]
            val existingIds = existing.messages.map { it.id }.toSet()
            val added = converted.filter { it.id !in existingIds }
            if (added.isNotEmpty()) {
                threads[idx] = existing.copy(messages = (existing.messages + added).takeLast(100))
                val next = cur.copy(chatThreads = threads)
                _gameState.value = next
                syncUiFromGame(next)
            }
        } else if (peerId.isNotBlank()) {
            val handle = "@" + peerName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "artiste" }
            threads.add(
                0,
                ChatThreadRecord(
                    contactId = peerId,
                    contactName = peerName,
                    contactRole = "Artiste en ligne",
                    handle = handle,
                    archetype = "online_player",
                    relationship = 55,
                    unreadCount = converted.count { !it.senderIsPlayer },
                    messages = converted
                )
            )
            val next = cur.copy(chatThreads = threads)
            _gameState.value = next
            syncUiFromGame(next)
        }
    }

    override fun onCleared() {
        super.onCleared()
        clearRealtimeSubscriptions()
    }

    private fun syncUiFromGame(
        game: AllStarzGameState,
        colorTheme: AllStarzColorTheme = _uiState.value.colorTheme,
        darkMode: Boolean = _uiState.value.darkMode,
        uiStyle: AllStarzUiStyle = _uiState.value.uiStyle,
        isHydrated: Boolean = true,
        timeTransition: Lot1TimeTransitionState = _uiState.value.timeTransition,
        feedbackBanner: String? = _uiState.value.feedbackBanner
    ) {
        val a = game.artist
        val maxSongStreams = game.songs.maxOfOrNull { it.totalStreams } ?: 0L
        val resolvedSubscribers = max(
            a.subscribers,
            if (a.subscribers == 0L && a.fans > 0L) (a.fans * 0.72).roundToLong() else a.subscribers
        )
        val mappedArtist = Lot1ArtistState(
            stageName = a.stageName,
            genreId = a.genreId,
            originId = a.originId,
            avatarUrl = a.avatarUrl,
            startAge = a.startAge,
            dayOffset = a.dayOffset,
            weeksActive = a.weeksActive,
            cash = a.cash,
            energy = a.energy,
            maxEnergy = a.maxEnergy,
            inspiration = a.inspiration,
            hype = a.hype,
            fame = a.fame,
            reputation = a.reputation,
            fans = a.fans,
            monthlyListeners = a.monthlyListeners,
            onlineFollowerCount = a.onlineFollowerCount,
            playerPostCount = a.playerPostCount,
            totalRevenue = a.totalRevenue,
            concertsPlayed = a.concertsPlayed,
            songsRecorded = game.songs.size,
            songsReleased = game.songs.count { it.released },
            projectsReleased = game.projects.count { it.format != "single" },
            maxSongStreams = maxSongStreams,
            bestChartRank = a.bestChartRank,
            skills = Lot1ArtistSkills(a.skills.vocals, a.skills.writing, a.skills.production, a.skills.stage),
            subscribers = resolvedSubscribers,
            uniqueListeners = a.uniqueListeners
        )

        val newsList = mutableListOf<Lot1NewsItem>()
        val majorDrama = game.dramaEngine.activeMajor
        val minorDrama = game.dramaEngine.activeMinor
        if (majorDrama != null) {
            newsList += Lot1NewsItem(
                id = "drama_major_${majorDrama.eventId}",
                title = "AllDrama · ${majorDrama.title}",
                subtitle = "${majorDrama.hashtag} · Phase ${majorDrama.currentPhase}/4",
                meta = "Buzz ${majorDrama.buzzMeter}",
                priority = true,
                target = Lot1NewsTarget.FAN_MODAL // Intercepted in NavHost to open AllDrama modal
            )
        } else if (minorDrama != null) {
            newsList += Lot1NewsItem(
                id = "drama_minor_${minorDrama.eventId}",
                title = "Usurpation · ${minorDrama.title}",
                subtitle = minorDrama.fakeAccount?.handle ?: "Compte suspect",
                meta = "Vérifier",
                priority = true,
                target = Lot1NewsTarget.FAN_MODAL
            )
        }

        game.streamNews.take(4).forEach { n ->
            newsList += Lot1NewsItem(
                id = n.id,
                title = n.title,
                subtitle = n.detail,
                meta = n.deltaText.ifBlank { n.dateLabel },
                priority = n.category == "drama",
                target = if (n.category == "drama" && (majorDrama != null || minorDrama != null)) Lot1NewsTarget.FAN_MODAL else Lot1NewsTarget.ALLPRESS
            )
        }

        val unreadAlerts = game.notifications.count { !it.read }.coerceAtMost(9)
        _uiState.value = Lot1UiState(
            hasStartedCareer = game.hasStartedCareer,
            isHydrated = isHydrated,
            colorTheme = colorTheme,
            darkMode = darkMode,
            uiStyle = uiStyle,
            artist = mappedArtist,
            claimedMissionIds = game.claimedMissionIds,
            streamNews = newsList,
            badges = Lot1NotificationBadges(
                chat = 0,
                apps = unreadAlerts,
                music = 0
            ),
            timeTransition = timeTransition,
            feedbackBanner = feedbackBanner,
            difficulty = game.difficulty
        )
    }

    private fun commitGame(next: AllStarzGameState, feedback: String? = _uiState.value.feedbackBanner) {
        _gameState.value = next
        syncUiFromGame(next, feedbackBanner = feedback)
        viewModelScope.launch {
            SimulationLock.mutex.withLock {
                repository.saveGameState(next)
            }
            if (next.hasStartedCareer) {
                FirebaseRtdbRepository.syncPlayer(next.playerId, next.artist)
                next.dramaEngine.activeMajor?.let { FirebaseRtdbRepository.publishDramaEvent(next.playerId, it) }
                val lifestyle = CareerEcosystemEngine.computeLifestyleStatus(next)
                FirebaseRtdbRepository.syncCareerEcosystemSnapshot(
                    playerId = next.playerId,
                    merchDropsCount = next.merchDrops.size,
                    merchRevenue = next.merchTotalRevenue,
                    luxuryAssetsCount = next.ownedLuxuryAssets.size,
                    luxuryPortfolioValue = lifestyle.totalAssetValue,
                    lifestyleTier = lifestyle.tierLabel,
                    agencyStaffCount = next.agencyStaff.size,
                    monthlyAgencyPayroll = next.agencyStaff.sumOf { it.monthlySalary }
                )
            }
        }
    }

    private fun persistTheme(theme: AllStarzColorTheme, dark: Boolean, style: AllStarzUiStyle) {
        viewModelScope.launch {
            themePrefs.edit { p ->
                p[ThemeKeys.COLOR_THEME] = theme.id
                p[ThemeKeys.DARK_MODE] = dark
                p[ThemeKeys.UI_STYLE] = style.id
            }
        }
    }

    fun startCareer(
        stageName: String,
        genreId: String,
        originId: String,
        avatarUrl: String,
        difficulty: DifficultyLevel = DifficultyLevel.NORMAL
    ) {
        val origin = Lot1Catalog.ORIGINS.firstOrNull { it.id == originId } ?: Lot1Catalog.ORIGINS.first()
        val cleanName = stageName.trim().ifBlank { "Nova" }.take(28)
        val pid = _gameState.value.playerId.ifBlank { "plr_${UUID.randomUUID().toString().take(8)}" }
        val diffCfg = DifficultyEngine.configFor(difficulty)
        val startingCash = max(500L, (origin.startingCash * diffCfg.startingCashMult).roundToLong())

        val artist = ArtistState(
            stageName = cleanName,
            genreId = genreId,
            originId = origin.id,
            avatarUrl = avatarUrl.ifBlank { Lot1Catalog.ARTIST_AVATARS.first().assetPath },
            startAge = 16,
            dayOffset = 0,
            weeksActive = 1,
            cash = startingCash,
            energy = 100,
            maxEnergy = 100,
            inspiration = 82,
            hype = origin.startingHype,
            fame = origin.startingFame,
            popularity = 0,
            reputation = 45,
            fans = origin.startingFans,
            monthlyListeners = 0L,
            subscribers = 0L,
            uniqueListeners = 0L,
            skills = ArtistSkills(origin.vocals, origin.writing, origin.production, origin.stage)
        )

        var next = EmpireEngine.initializeEmpire(
            AllStarzGameState(
                playerId = pid,
                hasStartedCareer = true,
                updatedAt = System.currentTimeMillis(),
                difficulty = difficulty,
                artist = artist,
                rivals = _gameState.value.rivals,
                chatThreads = _gameState.value.chatThreads,
                stageDesign = _gameState.value.stageDesign,
                streamNews = listOf(
                    StreamNewsRecord(
                        id = "launch_${System.currentTimeMillis()}",
                        title = "$cleanName lance sa carrière",
                        detail = "${origin.name} · ${difficulty.label} · AllPress",
                        dateLabel = "Jour 1",
                        category = "press",
                        deltaText = Lot1Catalog.formatCurrencyEuro(startingCash)
                    )
                )
            )
        )
        next = SocialUniverseEngine.ensurePopulated(next, _catalogs.value)
        next = GlobalSimulationEngine.ensureInitialized(next, _catalogs.value)
        next = StudioEngine.ensureIncomingCollabSeeded(next)
        next = IndustryBus.emit(next, "career.started", "CoreEngine", "start_$pid", "$cleanName (${origin.name} · ${difficulty.label})").first
        next = StatisticsIntegrityEngine.validateAndAuditState(next).first
        commitGame(next, "Carrière lancée (${difficulty.label}) avec ${Lot1Catalog.formatCurrencyEuro(startingCash)} !")
    }

    fun resetCareer() {
        viewModelScope.launch {
            val fresh = SimulationLock.mutex.withLock {
                repository.clearAll()
                val bundledRivals = repository.loadBundledWorldStateRivals()
                val seeded = SocialUniverseEngine.ensurePopulated(
                    EmpireEngine.initializeEmpire(
                        AllStarzGameState(
                            playerId = "plr_${UUID.randomUUID().toString().take(8)}",
                            hasStartedCareer = false,
                            rivals = bundledRivals
                        )
                    ),
                    _catalogs.value
                )
                CareerEcosystemEngine.ensureCandidatesPopulated(
                    GlobalSimulationEngine.ensureInitialized(seeded, _catalogs.value)
                )
            }
            _gameState.value = fresh
            syncUiFromGame(fresh, timeTransition = Lot1TimeTransitionState(), feedbackBanner = null)
        }
    }

    fun importLegacySaveJson(rawJson: String) {
        val parsed = repository.parseLegacyWebSaveJson(rawJson)
        parsed.onSuccess { imported ->
            val initialized = GlobalSimulationEngine.ensureInitialized(
                SocialUniverseEngine.ensurePopulated(
                    EmpireEngine.initializeEmpire(
                        imported.copy(rivals = _gameState.value.rivals)
                    ),
                    _catalogs.value
                ),
                _catalogs.value
            )
            commitGame(initialized, "Sauvegarde Web importée : ${initialized.artist.stageName} !")
        }.onFailure { err ->
            _uiState.update { it.copy(feedbackBanner = "Import invalide : ${err.message ?: "JSON incorrect"}") }
        }
    }

    fun setColorTheme(theme: AllStarzColorTheme) {
        val newDark = when (theme) {
            AllStarzColorTheme.LIGHT -> false
            AllStarzColorTheme.DARK -> true
            else -> _uiState.value.darkMode
        }
        persistTheme(theme, newDark, _uiState.value.uiStyle)
        syncUiFromGame(_gameState.value, colorTheme = theme, darkMode = newDark)
    }

    fun setDarkMode(dark: Boolean) {
        val cur = _uiState.value.colorTheme
        val nextTheme = when {
            dark && cur == AllStarzColorTheme.LIGHT -> AllStarzColorTheme.DARK
            !dark && cur == AllStarzColorTheme.DARK -> AllStarzColorTheme.LIGHT
            else -> cur
        }
        persistTheme(nextTheme, dark, _uiState.value.uiStyle)
        syncUiFromGame(_gameState.value, colorTheme = nextTheme, darkMode = dark)
    }

    fun setUiStyle(style: AllStarzUiStyle) {
        persistTheme(_uiState.value.colorTheme, _uiState.value.darkMode, style)
        syncUiFromGame(_gameState.value, uiStyle = style)
    }

    fun setDifficulty(level: DifficultyLevel) {
        val cur = _gameState.value
        if (cur.difficulty == level) return
        val next = cur.copy(difficulty = level)
        val audited = StatisticsIntegrityEngine.recordMutation(
            state = next,
            stat = "difficulty",
            previousValue = cur.difficulty.ordinal.toLong(),
            newValue = level.ordinal.toLong(),
            cause = "Changement de difficulté : ${level.label}",
            system = "DifficultyEngine"
        )
        commitGame(audited, "Difficulté ajustée : ${level.label} (${level.subtitle}).")
    }

    fun setAvatarUrl(url: String) {
        if (url.isBlank()) return
        val next = _gameState.value.copy(artist = _gameState.value.artist.copy(avatarUrl = url))
        commitGame(next, "Photo de profil mise à jour.")
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackBanner = null) }
    }

    fun dismissTimeTransition() {
        _uiState.update { it.copy(timeTransition = Lot1TimeTransitionState()) }
    }

    fun trainSkill(skillKey: String) {
        var cur = _gameState.value
        val a = cur.artist
        if (skillKey == "rest") {
            val baseRest = MarketEngine.scaleCostForDifficulty(cur, 90L)
            val restCost = if (a.cash >= baseRest) baseRest else 0L
            cur = cur.copy(
                artist = a.copy(
                    energy = (a.energy + 38).coerceAtMost(a.maxEnergy),
                    inspiration = (a.inspiration + 24).coerceAtMost(100)
                )
            )
            if (restCost > 0L) {
                cur = MarketEngine.recordTransaction(
                    state = cur,
                    label = "Repos & récupération",
                    category = "life",
                    amount = -restCost,
                    origin = "Gestion Artiste",
                    recipient = "Bien-être",
                    system = "CoreEngine"
                )
            }
            commitGame(cur, if (restCost > 0L) "Repos terminé (-${Lot1Catalog.formatCurrencyEuro(restCost)}) : +38 Vie · +24 Insp." else "Repos gratuit : +38 Vie · +24 Insp.")
            return
        }

        val coachCost = MarketEngine.scaleCostForDifficulty(cur, 80L)
        if (a.cash < coachCost) {
            _uiState.update { it.copy(feedbackBanner = "Il te faut ${Lot1Catalog.formatCurrencyEuro(coachCost)} pour une séance de coaching.") }
            return
        }
        if (a.energy < 15) {
            _uiState.update { it.copy(feedbackBanner = "Vie insuffisante (15 requis). Repose-toi d'abord !") }
            return
        }

        fun boost(v: Int): Int = (v + when {
            v < 50 -> 4
            v < 80 -> 3
            else -> 2
        }).coerceAtMost(100)

        val (skills, label) = when (skillKey) {
            "vocals" -> a.skills.copy(vocals = boost(a.skills.vocals)) to "Voix"
            "writing" -> a.skills.copy(writing = boost(a.skills.writing)) to "Plume"
            "production" -> a.skills.copy(production = boost(a.skills.production)) to "Prod"
            "stage" -> a.skills.copy(stage = boost(a.skills.stage)) to "Scène"
            else -> return
        }
        cur = MarketEngine.recordTransaction(
            state = cur,
            label = "Coaching $label",
            category = "training",
            amount = -coachCost,
            origin = "Compte Artiste",
            recipient = "Coach Vocal/Scène",
            system = "CoreEngine"
        )
        cur = cur.copy(
            artist = cur.artist.copy(
                energy = (cur.artist.energy - 15).coerceAtLeast(0),
                inspiration = (cur.artist.inspiration + 5).coerceAtMost(100),
                skills = skills
            )
        )
        commitGame(cur, "Coaching $label réussi (-${Lot1Catalog.formatCurrencyEuro(coachCost)} · -15 Vie · +5 Insp.) !")
    }

    fun claimMission(missionId: String) {
        val mission = _uiState.value.missions.firstOrNull { it.id == missionId } ?: return
        if (!mission.completed || mission.claimed) return
        var cur = MarketEngine.recordTransaction(
            state = _gameState.value,
            label = "Objectif : ${mission.title}",
            category = "event",
            amount = mission.rewardCash,
            origin = "Objectifs Carrière",
            recipient = _gameState.value.artist.stageName,
            eventId = "mission_$missionId",
            applyTaxOrFee = false,
            system = "CoreEngine"
        )
        cur = cur.copy(
            claimedMissionIds = cur.claimedMissionIds + missionId
        )
        commitGame(cur, "Objectif validé : +${Lot1Catalog.formatCurrencyEuro(mission.rewardCash)} !")
    }

    fun advanceTime(mode: String) {
        if (_uiState.value.timeTransition.isRunning) return
        val (days, label) = when (mode) {
            "day" -> 1 to "Passage au jour suivant…"
            "week" -> 7 to "Simulation de la semaine…"
            else -> 30 to "Simulation du mois…"
        }
        _uiState.update {
            it.copy(timeTransition = Lot1TimeTransitionState(isRunning = true, label = label))
        }

        viewModelScope.launch {
            delay(if (days == 1) 260L else if (days == 7) 360L else 440L)

            val (cur, beforeArtist, summary) = withContext(Dispatchers.Default) {
                SimulationLock.mutex.withLock {
                    val before = _gameState.value
                    val startArtist = before.artist
                    var next = before

                    for (step in 1..days) {
                        val prevWeek = next.artist.weeksActive.coerceAtLeast(1)
                        val nextDay = next.artist.dayOffset + 1
                        val nextWeek = max(1, (nextDay / 7) + 1)

                        next = next.copy(
                            artist = next.artist.copy(
                                dayOffset = nextDay,
                                weeksActive = nextWeek,
                                energy = (next.artist.energy + 10).coerceAtMost(next.artist.maxEnergy),
                                inspiration = (next.artist.inspiration + 5).coerceAtMost(100)
                            )
                        )
                        next = StudioEngine.processScheduledReleases(next)
                        next = DramaEngine.tickDay(next)
                        next = AudienceEngine.tickDailyAudience(next)
                        next = GlobalSimulationEngine.tickDay(next, _catalogs.value)

                        if (nextWeek > prevWeek) {
                            val dramaMult = DramaEngine.getStreamMultiplier(next)
                            val (afterStreams, _) = EmpireEngine.simulateWeeklyStreams(next, dramaMult)
                            next = afterStreams
                            next = EmpireEngine.tickEmpireWeek(next)
                            next = DramaEngine.tickWeek(next)
                            next = GlobalSimulationEngine.tickWeek(next, _catalogs.value)
                        }

                        if (nextDay > 0 && nextDay % 30 == 0) {
                            val livingCost = DifficultyEngine.fromGame(next).monthlyLivingExpense
                            next = MarketEngine.recordTransaction(
                                state = next,
                                label = "Frais personnels mensuels",
                                category = "life",
                                amount = -livingCost,
                                origin = "Gestion Artiste",
                                recipient = "Logement & Quotidien",
                                eventId = "living_m${nextDay / 30}",
                                system = "TimeEngine"
                            )
                        }
                    }

                    next = CareerEcosystemEngine.processMonthlyBilling(next)
                    next = next.copy(
                        globalSimulation = next.globalSimulation.copy(
                            lastRealCatchupMs = System.currentTimeMillis()
                        )
                    )
                    next = StatisticsIntegrityEngine.validateAndAuditState(next).first

                    val newDay = next.artist.dayOffset
                    val newWeek = next.artist.weeksActive
                    val newDate = Lot1Catalog.formatAccueilDateSingle(newDay)
                    val cashDelta = next.artist.cash - startArtist.cash
                    val fansDelta = next.artist.fans - startArtist.fans
                    val listenersDelta = next.artist.monthlyListeners - startArtist.monthlyListeners

                    val highlight = when {
                        next.dramaEngine.activeMajor != null -> "Alerte AllDrama active : ${next.dramaEngine.activeMajor!!.hashtag} !"
                        days >= 30 -> "Mois simulé · Frais, royalties & industrie mondiale mis à jour."
                        days == 7 -> "Semaine simulée · Marché, rivaux & audience actualisés."
                        else -> "Nouvelle journée au calendrier."
                    }

                    next = next.copy(
                        streamNews = (listOf(
                            StreamNewsRecord(
                                id = "tick_${System.currentTimeMillis()}",
                                title = when (days) {
                                    1 -> "Journée du $newDate"
                                    7 -> "Bilan hebdo · S$newWeek"
                                    else -> "Bilan mensuel · $newDate"
                                },
                                detail = highlight,
                                dateLabel = "J${newDay + 1}",
                                category = "news",
                                deltaText = if (cashDelta != 0L) "${if (cashDelta > 0) "+" else ""}${Lot1Catalog.formatCurrencyEuro(cashDelta)}" else ""
                            )
                        ) + next.streamNews).take(40)
                    )
                    next = SocialUniverseEngine.recordChartSnapshot(next)
                    next = IndustryBus.emit(next, "time.advanced", "CoreEngine", summary = "+$days jour(s) → $newDate").first
                    repository.saveGameState(next)

                    val sum = Lot1TimeDeltaSummary(
                        periodLabel = when (days) { 1 -> "+1 Jour"; 7 -> "+1 Semaine"; else -> "+1 Mois" },
                        daysAdvanced = days,
                        newDateLabel = newDate,
                        cashDelta = cashDelta,
                        energyDelta = next.artist.energy - startArtist.energy,
                        inspirationDelta = next.artist.inspiration - startArtist.inspiration,
                        fansDelta = fansDelta,
                        listenersDelta = listenersDelta,
                        highlightNote = highlight
                    )
                    Triple(next, startArtist, sum)
                }
            }

            _gameState.value = cur
            syncUiFromGame(
                game = cur,
                timeTransition = Lot1TimeTransitionState(isRunning = false, label = "", summary = summary)
            )
            if (cur.hasStartedCareer) {
                FirebaseRtdbRepository.syncPlayer(cur.playerId, cur.artist)
            }
        }
    }

    // AllDrama 1.1 public actions
    fun dramaChooseEscalation(optionId: String) {
        val res = DramaEngine.chooseEscalationDecision(_gameState.value, optionId)
        commitGame(res.state, res.message)
    }

    fun dramaChoosePeak(optionId: String) {
        val res = DramaEngine.choosePeakDecision(_gameState.value, optionId)
        commitGame(res.state, res.message)
    }

    fun dramaSubmitStatement(toneId: String, text: String) {
        val res = DramaEngine.submitOfficialStatement(_gameState.value, toneId, text)
        commitGame(res.state, res.message)
    }

    fun dramaVerifyClues(clueIds: Set<String>) {
        val res = DramaEngine.verifyImpersonationClues(_gameState.value, clueIds)
        commitGame(res.state, res.message)
    }

    fun dramaResolveImpersonation(optionId: String) {
        val res = DramaEngine.resolveImpersonationAction(_gameState.value, optionId)
        commitGame(res.state, res.message)
    }

    // LOT 3 Studio 2.1.3 actions
    fun studioCreateSingle(
        title: String,
        genreId: String,
        subGenres: List<String>,
        themes: List<String>,
        durationSec: Int,
        explicit: Boolean,
        isCollab: Boolean,
        featuringName: String,
        coverColorHex: String,
        releaseNow: Boolean,
        coverUri: String = "",
        isDissTrack: Boolean = false,
        lyrics: String = "",
        saveAsWritten: Boolean = true
    ) {
        val res = StudioEngine.createSingle(
            state = _gameState.value,
            title = title,
            genreId = genreId,
            subGenres = subGenres,
            themes = themes,
            durationSec = durationSec,
            explicit = explicit,
            isCollab = isCollab,
            featuringName = featuringName,
            coverColorHex = coverColorHex,
            releaseImmediately = releaseNow && !saveAsWritten,
            coverUri = coverUri,
            isDissTrack = isDissTrack,
            lyrics = lyrics,
            saveAsWritten = saveAsWritten
        )
        val nextState = if (releaseNow && !saveAsWritten) {
            SocialUniverseEngine.appendAutoPressArticle(
                state = res.state,
                title = "${res.state.artist.stageName} dévoile son nouveau single « ${title.ifBlank { "Inédit" }} »",
                subtitle = "Disponible immédiatement sur Alltify, AllRadio et AllCharts.",
                body = "${res.state.artist.stageName} enrichit son catalogue avec le titre « ${title.ifBlank { "Inédit" }} » (${genreId.uppercase()}). Les premiers retours des fans sur AllX et AllTok sont déjà suivis de près par la rédaction AllPress.",
                category = "Musique",
                accentHex = coverColorHex.ifBlank { "#7C3AED" },
                isBreaking = true
            )
        } else res.state
        commitGame(nextState, res.message)
    }

    fun studioRecordWrittenSingle(songId: String) {
        val res = StudioEngine.recordWrittenSingle(_gameState.value, songId)
        commitGame(res.state, res.message)
    }

    fun studioToggleReserveForAlbum(songId: String) {
        val res = StudioEngine.toggleReserveForAlbum(_gameState.value, songId)
        commitGame(res.state, res.message)
    }

    fun studioCreateAlbum(
        title: String,
        trackIds: List<String>,
        coverColorHex: String,
        releaseNow: Boolean,
        format: String = "album",
        concept: String = "",
        coverUri: String = "",
        scheduledDay: Int = -1,
        platforms: List<String> = listOf("alltify", "allmusic", "allcloud", "allradio", "alltub"),
        promoMethod: String = "",
        parentAlbumId: String = ""
    ) {
        val res = StudioEngine.createAlbum(
            state = _gameState.value,
            title = title,
            trackIds = trackIds,
            coverColorHex = coverColorHex,
            releaseNow = releaseNow,
            format = format,
            concept = concept,
            coverUri = coverUri,
            scheduledDay = scheduledDay,
            platforms = platforms,
            promoMethod = promoMethod,
            parentAlbumId = parentAlbumId
        )
        val publishImmediate = releaseNow && scheduledDay <= _gameState.value.artist.dayOffset
        val nextState = if (publishImmediate && res.state.projects.size > _gameState.value.projects.size) {
            SocialUniverseEngine.appendAutoPressArticle(
                state = res.state,
                title = "Sortie événement : « ${title.ifBlank { "Nouvel Album" }} » de ${res.state.artist.stageName}",
                subtitle = "${trackIds.size} pistes réunies sur un projet ambitieux.",
                body = "Avec « ${title.ifBlank { "Nouvel Album" }} », ${res.state.artist.stageName} frappe un grand coup dans le classement Albums d'AllCharts. Une tournée AllTicket pourrait suivre dans les prochaines semaines.",
                category = "Musique",
                accentHex = coverColorHex.ifBlank { "#8B5CF6" },
                isBreaking = true
            )
        } else res.state
        commitGame(nextState, res.message)
    }

    fun studioReleaseSingle(
        songId: String,
        scheduledDay: Int = -1,
        platforms: List<String> = listOf("alltify", "allmusic", "allcloud")
    ) {
        val songTitle = _gameState.value.songs.firstOrNull { it.id == songId }?.title ?: "Nouveau titre"
        val res = StudioEngine.releaseSingle(_gameState.value, songId, scheduledDay, platforms)
        val isPublishedNow = res.success && (scheduledDay <= _gameState.value.artist.dayOffset)
        val nextState = if (isPublishedNow) {
            SocialUniverseEngine.appendAutoPressArticle(
                state = res.state,
                title = "${res.state.artist.stageName} publie « $songTitle » en streaming",
                subtitle = "Le morceau entre officiellement en compétition sur AllCharts.",
                body = "Longtemps gardé au studio, « $songTitle » est désormais disponible pour les auditeurs sur Alltify et prêt à être pitché sur AllRadio.",
                category = "Musique",
                accentHex = "#10B981"
            )
        } else res.state
        commitGame(nextState, res.message)
    }

    fun studioUpgradeMixMaster(songId: String, tierId: String) {
        val res = StudioEngine.upgradeMixMaster(_gameState.value, songId, tierId)
        commitGame(res.state, res.message)
    }

    fun studioShootVideo(songId: String) {
        val res = StudioEngine.shootMusicVideo(_gameState.value, songId)
        commitGame(res.state, res.message)
    }

    fun studioLaunchPromo(songId: String, promoId: String) {
        val res = StudioEngine.launchPromo(_gameState.value, songId, promoId)
        commitGame(res.state, res.message)
    }

    fun studioSelectOrBuyStudio(studioId: String) {
        val res = StudioEngine.selectOrBuyStudio(_gameState.value, studioId)
        commitGame(res.state, res.message)
    }

    fun studioBuyEquipment(equipId: String) {
        val res = StudioEngine.buyEquipment(_gameState.value, equipId)
        commitGame(res.state, res.message)
    }

    fun studioSelectProducer(producerId: String) {
        val res = StudioEngine.selectProducer(_gameState.value, producerId)
        commitGame(res.state, res.message)
    }

    fun studioEnsureCollabsSeeded() {
        val seeded = StudioEngine.ensureIncomingCollabSeeded(_gameState.value)
        if (seeded !== _gameState.value) {
            _gameState.value = seeded
            syncUiFromGame(seeded)
            viewModelScope.launch { repository.saveGameState(seeded) }
        }
    }

    fun studioSendCollab(
        artistId: String,
        trackMode: String,
        songId: String,
        futureTitle: String,
        feeOffer: Long,
        revenueSplit: Int,
        rightsSplit: Int,
        versesCount: Int,
        conditions: String,
        conceptNote: String
    ) {
        val prev = _gameState.value
        val res = StudioEngine.sendCollabRequest(
            state = prev,
            artistId = artistId,
            trackMode = trackMode,
            songId = songId,
            futureTitle = futureTitle,
            feeOffer = feeOffer,
            revenueSplit = revenueSplit,
            rightsSplit = rightsSplit,
            versesCount = versesCount,
            conditions = conditions,
            conceptNote = conceptNote
        )
        if (res.success) {
            res.state.collabRequests.firstOrNull()?.let { created ->
                FirebaseRtdbRepository.publishFeaturingRequest(
                    playerId = prev.playerId,
                    targetPlayerId = artistId,
                    songTitle = created.songTitle,
                    fee = created.feeOffer,
                    reqId = created.id,
                    fromArtistName = prev.artist.stageName,
                    toArtistName = created.artistName,
                    songId = created.songId,
                    revenueSplit = created.revenueSplit,
                    rightsSplit = created.rightsSplit,
                    versesCount = created.versesCount,
                    conditions = created.conditions,
                    conceptNote = created.conceptNote,
                    trackMode = created.trackMode
                )
            }
        }
        commitGame(res.state, res.message)
    }

    fun studioRespondCollab(reqId: String, accept: Boolean, acceptCounter: Boolean = false) {
        val res = StudioEngine.respondCollabRequest(_gameState.value, reqId, accept, acceptCounter)
        if (res.success) {
            res.state.collabRequests.firstOrNull { it.id == reqId }?.let { updated ->
                FirebaseRtdbRepository.respondFeaturingRequest(reqId, updated.status)
            }
        }
        commitGame(res.state, res.message)
    }

    fun studioConfirmCollab(reqId: String) {
        val res = StudioEngine.confirmCollabRequest(_gameState.value, reqId)
        if (res.success) {
            FirebaseRtdbRepository.respondFeaturingRequest(reqId, "confirmed")
        }
        commitGame(res.state, res.message)
    }

    fun studioCounterCollab(reqId: String, fee: Long, revSplit: Int, rightsSplit: Int, verses: Int) {
        val res = StudioEngine.counterCollabRequest(_gameState.value, reqId, fee, revSplit, rightsSplit, verses)
        if (res.success) {
            FirebaseRtdbRepository.respondFeaturingRequest(
                featId = reqId,
                status = "countered",
                counterFee = fee,
                counterRevenueSplit = revSplit,
                counterRightsSplit = rightsSplit,
                counterVersesCount = verses
            )
        }
        commitGame(res.state, res.message)
    }

    fun studioCancelCollab(reqId: String) {
        val res = StudioEngine.cancelCollabRequest(_gameState.value, reqId)
        if (res.success) {
            FirebaseRtdbRepository.respondFeaturingRequest(reqId, "cancelled")
        }
        commitGame(res.state, res.message)
    }

    // LOT 4 AllTicket & AllStage actions
    fun tourPlayShow(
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
    ) {
        val (next, msg) = TourAndStageEngine.bookAndPlayShow(
            state = _gameState.value,
            city = city,
            venue = venue,
            standardPrice = stdPrice,
            premiumPrice = premPrice,
            vipPrice = vipPrice,
            backstagePrice = backPrice,
            openerName = openerName,
            openerCost = openerCost,
            sponsorName = sponsorName,
            sponsorBonus = sponsorBonus,
            stageCatalog = _catalogs.value.stageCatalog
        )
        val withPress = SocialUniverseEngine.appendAutoPressArticle(
            state = next,
            title = "${next.artist.stageName} enflamme ${venue.name} à ${city.name}",
            subtitle = "Une étape mémorable sur la route d'AllTicket.",
            body = "Devant le public de ${city.name} (${city.country}), ${next.artist.stageName} a livré un show porté par sa scénographie AllStage. Les retombées en notoriété et en ventes de merch sont déjà visibles dans AllFinance.",
            category = "Tournées",
            accentHex = "#0EA5E9"
        )
        commitGame(withPress, msg)
    }

    fun tourSaveDraft(
        name: String,
        typeId: String,
        concept: String,
        movieTitle: String,
        hasFilm: Boolean,
        setlistIds: List<String>,
        stageTemplateId: String,
        distanceKm: Double
    ) {
        val cur = _gameState.value
        val cleanName = name.trim().ifBlank { "Tournée ${cur.artist.stageName}" }
        val tour = TourRecord(
            id = "tour_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            typeId = typeId.ifBlank { "national_tour" },
            status = "active",
            concept = concept.trim(),
            movieTitle = movieTitle.trim(),
            hasConcertFilm = hasFilm,
            setlistSongIds = setlistIds,
            stageTemplateId = stageTemplateId.ifBlank { cur.stageDesign.templateId },
            totalDistanceKm = distanceKm
        )
        var next = cur.copy(
            tours = listOf(tour) + cur.tours,
            artist = cur.artist.copy(hype = (cur.artist.hype + 4).coerceIn(0, 100))
        )
        next = SocialUniverseEngine.appendAutoPressArticle(
            state = next,
            title = "Tournée annoncée : $cleanName",
            subtitle = "${setlistIds.size} titre(s) en setlist · ${distanceKm.toInt()} km planifiés.",
            body = "${cur.artist.stageName} officialise « $cleanName » via AllTicket${if (hasFilm) ", accompagnée du film concert « ${movieTitle.ifBlank { "Live Movie" }} »" else ""}. La billetterie est ouverte avec une scénographie issue d'AllStage.",
            category = "Tournées",
            accentHex = "#F59E0B",
            isBreaking = true
        )
        commitGame(next, "Tournée « $cleanName » publiée sur AllTicket !")
    }

    fun stageUpdateDesign(design: StageDesignState) {
        val cur = _gameState.value
        val activeId = cur.activeStageProjectId
        val exists = cur.stageProjects.any { it.id == activeId }
        val updatedProjects = if (exists) {
            cur.stageProjects.map { proj ->
                if (proj.id == activeId) proj.copy(design = design, updatedDay = cur.artist.dayOffset) else proj
            }
        } else {
            val newId = activeId.ifBlank { "stg_${UUID.randomUUID().toString().take(6)}" }
            listOf(
                SavedStageProject(
                    id = newId,
                    design = design,
                    updatedDay = cur.artist.dayOffset
                )
            ) + cur.stageProjects
        }
        val nextId = if (exists) activeId else updatedProjects.first().id
        val isExplicitSave = design == cur.stageDesign
        if (isExplicitSave && cur.hasStartedCareer) {
            FirebaseRtdbRepository.syncStageDesign(cur.playerId, nextId, design)
        }
        commitGame(
            cur.copy(
                stageDesign = design,
                stageProjects = updatedProjects,
                activeStageProjectId = nextId
            ),
            if (isExplicitSave) "Scène AllStage sauvegardée." else null
        )
    }

    fun stageCreateBlank() {
        val cur = _gameState.value
        val blank = TourAndStageEngine.applyStageTemplate("blank", _catalogs.value.stageCatalog).copy(
            name = "Nouvelle Scène ${cur.stageProjects.size + 1}"
        )
        val proj = SavedStageProject(
            id = "stg_${UUID.randomUUID().toString().take(6)}",
            design = blank,
            updatedDay = cur.artist.dayOffset
        )
        commitGame(
            cur.copy(
                stageDesign = blank,
                stageProjects = listOf(proj) + cur.stageProjects,
                activeStageProjectId = proj.id
            ),
            "Scène vierge créée."
        )
    }

    fun stageCreateFromTemplate(templateId: String) {
        val cur = _gameState.value
        val design = TourAndStageEngine.applyStageTemplate(templateId, _catalogs.value.stageCatalog)
        val proj = SavedStageProject(
            id = "stg_${UUID.randomUUID().toString().take(6)}",
            design = design,
            updatedDay = cur.artist.dayOffset
        )
        commitGame(
            cur.copy(
                stageDesign = design,
                stageProjects = listOf(proj) + cur.stageProjects,
                activeStageProjectId = proj.id
            ),
            "Modèle « ${design.name} » chargé."
        )
    }

    fun stageOpenProject(projectId: String) {
        val cur = _gameState.value
        val proj = cur.stageProjects.firstOrNull { it.id == projectId } ?: return
        commitGame(cur.copy(stageDesign = proj.design, activeStageProjectId = proj.id), null)
    }

    fun stageRenameProject(projectId: String, newName: String) {
        val clean = newName.trim().take(48)
        if (clean.isBlank()) return
        val cur = _gameState.value
        val nextProjects = cur.stageProjects.map {
            if (it.id == projectId) it.copy(design = it.design.copy(name = clean), updatedDay = cur.artist.dayOffset) else it
        }
        val nextActiveDesign = if (cur.activeStageProjectId == projectId) cur.stageDesign.copy(name = clean) else cur.stageDesign
        commitGame(cur.copy(stageProjects = nextProjects, stageDesign = nextActiveDesign), "Scène renommée en « $clean ».")
    }

    fun stageDuplicateProject(projectId: String) {
        val cur = _gameState.value
        val orig = cur.stageProjects.firstOrNull { it.id == projectId } ?: return
        val copyProj = orig.copy(
            id = "stg_${UUID.randomUUID().toString().take(6)}",
            design = orig.design.copy(name = "${orig.design.name} (Copie)"),
            isFavorite = false,
            updatedDay = cur.artist.dayOffset
        )
        commitGame(cur.copy(stageProjects = listOf(copyProj) + cur.stageProjects), "Scène dupliquée.")
    }

    fun stageToggleFavoriteProject(projectId: String) {
        val cur = _gameState.value
        val nextProjects = cur.stageProjects.map {
            if (it.id == projectId) it.copy(isFavorite = !it.isFavorite) else it
        }
        commitGame(cur.copy(stageProjects = nextProjects), null)
    }

    fun stageAssociateTour(projectId: String, tourId: String?) {
        val cur = _gameState.value
        val targetTour = tourId?.let { id -> cur.tours.firstOrNull { it.id == id } } ?: cur.tours.firstOrNull()
        val resolvedTourId = targetTour?.id ?: "tour_active"
        val nextProjects = cur.stageProjects.map {
            if (it.id == projectId) it.copy(associatedTourId = if (it.associatedTourId == resolvedTourId) null else resolvedTourId) else it
        }
        val linked = nextProjects.firstOrNull { it.id == projectId }?.associatedTourId != null
        commitGame(
            cur.copy(stageProjects = nextProjects),
            if (linked) "Scène associée à la tournée${targetTour?.let { " « ${it.name} »" } ?: ""}." else "Scène dissociée de la tournée."
        )
    }

    fun stageDeleteProject(projectId: String) {
        val cur = _gameState.value
        val remaining = cur.stageProjects.filterNot { it.id == projectId }
        val nextActive = remaining.firstOrNull()
        commitGame(
            cur.copy(
                stageProjects = remaining,
                activeStageProjectId = nextActive?.id ?: "",
                stageDesign = nextActive?.design ?: cur.stageDesign
            ),
            "Projet AllStage supprimé."
        )
    }

    // LOT 5 Apps & Chat + 2.1.3 Finalisation Integrale actions
    fun appPublishPost(platform: String, text: String, hashtag: String) {
        val cur = _gameState.value
        val likes = max(12, ((cur.artist.fans / 12L) + Random.nextLong(8, 120)).toInt())
        val views = max(180, likes * 14)
        val postId = "pst_${UUID.randomUUID().toString().take(8)}"
        val post = SocialPostRecord(
            id = postId,
            platform = platform,
            authorName = cur.artist.stageName,
            authorHandle = "@${cur.artist.stageName.lowercase().replace(" ", "")}",
            isPlayer = true,
            verified = cur.artist.fame >= 25,
            text = text,
            hashtag = hashtag,
            likes = likes,
            reposts = max(2, likes / 6),
            comments = max(1, likes / 8),
            views = views,
            dayOffset = cur.artist.dayOffset
        )
        val (withAud, subsGain, fanGain) = AudienceEngine.applySocialPublication(
            state = cur.copy(socialPosts = listOf(post) + cur.socialPosts),
            platform = platform,
            views = views,
            likes = likes,
            hypeBonus = 3,
            cause = "Post ${platform.uppercase()}"
        )
        FirebaseRtdbRepository.publishSocialPost(
            playerId = cur.playerId,
            postId = postId,
            platform = platform,
            authorName = cur.artist.stageName,
            text = text,
            hashtag = hashtag
        )
        commitGame(withAud, "Post publié sur ${platform.uppercase()} (+$subsGain abonnés · +$fanGain fans) !")
    }

    fun appToggleAllXSubscribe() {
        val cur = _gameState.value
        val nextVal = !cur.allxVerified
        commitGame(
            cur.copy(allxVerified = nextVal),
            if (nextVal) "Badge AllX Vérifié ✓ activé sur ton compte !" else "Abonnement AllX Vérifié suspendu."
        )
    }

    fun appLaunchViralChallenge(songId: String) {
        val cur = _gameState.value
        val song = cur.songs.firstOrNull { it.id == songId } ?: return
        val diff = DifficultyEngine.fromGame(cur)
        val boost = max(260L, (((song.quality * 16L) + Random.nextLong(120, 650)) * diff.streamYieldMult).roundToLong())
        val (updatedSong, withAud) = AudienceEngine.applyTrackListening(cur, song, boost, "viral")
        val next = withAud.copy(
            viralChallengesCount = withAud.viralChallengesCount + 1,
            songs = withAud.songs.map {
                if (it.id == songId) updatedSong.copy(
                    viralScore = (updatedSong.viralScore + 14).coerceAtMost(100),
                    weeklyStreams = updatedSong.weeklyStreams + boost,
                    totalStreams = updatedSong.totalStreams + boost
                ) else it
            },
            artist = withAud.artist.copy(hype = (withAud.artist.hype + 7).coerceIn(0, 100))
        )
        val audited = StatisticsIntegrityEngine.recordArtistAudit(cur, next, "Challenge AllTok : ${song.title}", songId, "AllTok")
        commitGame(audited, "Challenge AllTok lancé (+$boost streams) !")
    }

    fun appPitchPlaylist(playlistId: String) {
        val cur = _gameState.value
        val pl = _catalogs.value.appsCatalog.playlists.firstOrNull { it.id == playlistId } ?: return
        val diff = DifficultyEngine.fromGame(cur)
        val streamGain = max(350L, (pl.boostPct * 45L * diff.streamYieldMult).roundToLong())
        val targetSong = cur.songs.filter { it.released }.maxByOrNull { it.releaseDay }
        val next = if (targetSong != null) {
            val (updatedSong, withAud) = AudienceEngine.applyTrackListening(cur, targetSong, streamGain, "playlist")
            withAud.copy(
                pitchedPlaylistIds = withAud.pitchedPlaylistIds + playlistId,
                songs = withAud.songs.map {
                    if (it.id == targetSong.id) updatedSong.copy(
                        playlistAdds = updatedSong.playlistAdds + 1,
                        weeklyStreams = updatedSong.weeklyStreams + streamGain,
                        totalStreams = updatedSong.totalStreams + streamGain
                    ) else it
                },
                artist = withAud.artist.copy(hype = (withAud.artist.hype + 4).coerceIn(0, 100))
            )
        } else {
            cur.copy(
                pitchedPlaylistIds = cur.pitchedPlaylistIds + playlistId,
                artist = cur.artist.copy(hype = (cur.artist.hype + 4).coerceIn(0, 100))
            )
        }
        val audited = StatisticsIntegrityEngine.recordArtistAudit(cur, next, "Pitch Playlist ${pl.name}", playlistId, "Alltify")
        commitGame(audited, if (targetSong != null) "Playlist ${pl.name} pitchée (+$streamGain écoutes) !" else "Pitch ${pl.name} enregistré (publie un titre pour déclencher les écoutes) !")
    }

    fun appPitchRadio(stationId: String, songId: String) {
        val cur = _gameState.value
        val st = _catalogs.value.appsCatalog.radioStations.firstOrNull { it.id == stationId } ?: return
        val song = cur.songs.firstOrNull { it.id == songId } ?: return
        val scaledFee = MarketEngine.scaleCostForDifficulty(cur, st.fee)
        if (cur.artist.cash < scaledFee) {
            _uiState.update { it.copy(feedbackBanner = "Budget insuffisant (${Lot1Catalog.formatCurrencyEuro(scaledFee)} requis pour ${st.name}).") }
            return
        }
        val diff = DifficultyEngine.fromGame(cur)
        val threshold = st.minPop + 42 + diff.mediaStrictnessOffset
        val accepted = (song.quality + cur.artist.fame) >= threshold || Random.nextInt(100) < (58 - diff.mediaStrictnessOffset).coerceIn(20, 85)
        val gain = if (accepted) max(800L, ((st.reach / 450L) * diff.streamYieldMult).roundToLong()) else 0L
        var next = MarketEngine.recordTransaction(
            state = cur,
            label = "Pitch radio ${st.name}",
            category = "promo",
            amount = -scaledFee,
            origin = "Compte Artiste",
            recipient = st.name,
            eventId = "radio_${stationId}_${songId}",
            system = "AllRadio"
        )
        next = next.copy(
            radioPitches = listOf(
                RadioPitchRecord("rp_${UUID.randomUUID().toString().take(6)}", st.id, st.name, song.id, song.title, accepted, gain, next.artist.dayOffset)
            ) + next.radioPitches,
            artist = next.artist.copy(hype = (next.artist.hype + if (accepted) 6 else 1).coerceIn(0, 100))
        )
        if (accepted && gain > 0L) {
            val streamFromRadio = max(120L, gain / 3L)
            val (updatedSong, withAud) = AudienceEngine.applyTrackListening(next, song, streamFromRadio, "radio")
            next = withAud.copy(
                songs = withAud.songs.map {
                    if (it.id == songId) updatedSong.copy(
                        radioAirplay = updatedSong.radioAirplay + gain,
                        totalStreams = updatedSong.totalStreams + streamFromRadio
                    ) else it
                }
            )
        }
        commitGame(next, if (accepted) "${st.name} ajoute \"${song.title}\" en rotation !" else "${st.name} décline pour l'instant.")
    }

    fun appEnterAward(ceremonyId: String, categoryId: String) {
        val cur = _gameState.value
        val cer = _catalogs.value.appsCatalog.awardCeremonies.firstOrNull { it.id == ceremonyId } ?: return
        val cat = cer.categories.firstOrNull { it.id == categoryId } ?: return
        val diff = DifficultyEngine.fromGame(cur)
        val score = cur.artist.fame + cur.artist.hype + (cur.songs.maxOfOrNull { it.quality } ?: 40)
        val won = score >= (cer.prestige + 45 + diff.mediaStrictnessOffset) || Random.nextInt(100) < (42 - diff.mediaStrictnessOffset).coerceIn(18, 65)
        val year = 2026 + (cur.artist.dayOffset / 365)
        var next = cur.copy(
            awardWins = listOf(
                AwardWinRecord("awd_${UUID.randomUUID().toString().take(6)}", cer.id, cer.name, cat.name, year, won)
            ) + cur.awardWins
        )
        if (won) {
            next = MarketEngine.recordTransaction(
                state = next,
                label = "Prix ${cer.shortName} · ${cat.name}",
                category = "event",
                amount = 5000L,
                origin = cer.name,
                recipient = cur.artist.stageName,
                eventId = "awd_${cer.id}_${cat.id}_$year",
                applyTaxOrFee = true,
                system = "AllAwards"
            )
            next = next.copy(
                artist = next.artist.copy(
                    fame = (next.artist.fame + 8).coerceIn(0, 100),
                    reputation = (next.artist.reputation + 6).coerceIn(0, 100),
                    hype = (next.artist.hype + 12).coerceIn(0, 100)
                )
            )
            FirebaseRtdbRepository.syncAwardWin(
                awardId = "awd_${cer.id}_${cat.id}_$year",
                playerId = cur.playerId,
                ceremonyName = cer.name,
                categoryName = cat.name,
                year = year
            )
            next = SocialUniverseEngine.appendAutoPressArticle(
                state = next,
                title = "${cur.artist.stageName} remporte ${cer.shortName} (${cat.name})",
                subtitle = "Consécration majeure lors de la cérémonie $year.",
                body = "Le jury et le public ont sacré ${cur.artist.stageName} dans la catégorie ${cat.name}. Cette récompense booste immédiatement sa cote auprès des marques et des promoteurs.",
                category = "Récompenses",
                accentHex = "#EAB308",
                isBreaking = true
            )
        }
        commitGame(next, if (won) "🏆 Victoire ${cer.shortName} : ${cat.name} (+5 000 € brut) !" else "Nomination ${cer.shortName} : pas remporté cette année.")
    }

    fun appVoteAward(ceremonyId: String, categoryId: String, nomineeName: String, isPlayer: Boolean) {
        val cur = _gameState.value
        val year = 2026 + (cur.artist.dayOffset / 365)
        val vote = AwardVoteRecord(
            ceremonyId = ceremonyId,
            categoryId = categoryId,
            nomineeName = nomineeName,
            isPlayerNominee = isPlayer,
            year = year
        )
        val updated = cur.awardVotes.filterNot { it.ceremonyId == ceremonyId && it.categoryId == categoryId && it.year == year } + vote
        val next = cur.copy(
            awardVotes = updated,
            artist = if (isPlayer) cur.artist.copy(hype = (cur.artist.hype + 2).coerceIn(0, 100)) else cur.artist
        )
        commitGame(next, "Vote enregistré pour $nomineeName !")
    }

    fun appSignDeal(dealId: String) {
        val cur = _gameState.value
        val d = _catalogs.value.appsCatalog.dealMarketplace.firstOrNull { it.id == dealId } ?: return
        if (dealId in cur.signedDealIds) return
        val nego = cur.dealNegotiations.firstOrNull { it.dealId == dealId }
        val baseAmt = nego?.currentOffer ?: d.baseAmount
        val dealMult = CareerEcosystemEngine.getAgencyDealMult(cur)
        val amount = (baseAmt * dealMult).roundToLong()
        var next = MarketEngine.recordTransaction(
            state = cur,
            label = "Deal ${d.partner}",
            category = "contract",
            amount = amount,
            origin = d.partner,
            recipient = cur.artist.stageName,
            eventId = "deal_$dealId",
            applyTaxOrFee = true,
            system = "AllDeals"
        )
        val updatedNegos = next.dealNegotiations.map {
            if (it.dealId == dealId) it.copy(status = "accepted", partnerReply = "Contrat signé et versé !") else it
        }
        next = next.copy(
            signedDealIds = next.signedDealIds + dealId,
            dealNegotiations = updatedNegos,
            artist = next.artist.copy(
                fame = (next.artist.fame + 2).coerceIn(0, 100),
                reputation = (next.artist.reputation + 3).coerceIn(0, 100)
            )
        )
        val netCredited = next.artist.cash - cur.artist.cash
        commitGame(next, "Contrat signé avec ${d.partner} (+${Lot1Catalog.formatCurrencyEuro(netCredited)} net) !")
    }

    fun appCounterOfferDeal(dealId: String, requestedAmount: Long) {
        val cur = _gameState.value
        val d = _catalogs.value.appsCatalog.dealMarketplace.firstOrNull { it.id == dealId } ?: return
        if (dealId in cur.signedDealIds) return
        val ratio = requestedAmount.toDouble() / d.baseAmount.coerceAtLeast(1L).toDouble()
        val (status, agreed, reply) = when {
            ratio <= 1.18 -> Triple("countered", requestedAmount, "${d.partner} accepte ta contre-offre !")
            ratio <= 1.42 -> {
                val mid = ((d.baseAmount + requestedAmount) / 2L)
                Triple("countered", mid, "${d.partner} propose un compromis à ${Lot1Catalog.formatCurrencyEuro(mid)}.")
            }
            else -> Triple("refused", d.baseAmount, "${d.partner} trouve ce montant trop élevé.")
        }
        val rec = DealNegotiationRecord(
            dealId = dealId,
            partner = d.partner,
            title = d.title,
            kind = d.kind,
            originalAmount = d.baseAmount,
            currentOffer = agreed,
            status = status,
            partnerReply = reply,
            dayOffset = cur.artist.dayOffset
        )
        val next = cur.copy(
            dealNegotiations = listOf(rec) + cur.dealNegotiations.filterNot { it.dealId == dealId }
        )
        commitGame(next, reply)
    }

    fun appRefuseDeal(dealId: String) {
        val cur = _gameState.value
        val d = _catalogs.value.appsCatalog.dealMarketplace.firstOrNull { it.id == dealId } ?: return
        val rec = DealNegotiationRecord(
            dealId = dealId,
            partner = d.partner,
            title = d.title,
            kind = d.kind,
            originalAmount = d.baseAmount,
            currentOffer = d.baseAmount,
            status = "refused",
            partnerReply = "Offre déclinée.",
            dayOffset = cur.artist.dayOffset
        )
        val next = cur.copy(
            dealNegotiations = listOf(rec) + cur.dealNegotiations.filterNot { it.dealId == dealId }
        )
        commitGame(next, "Offre ${d.partner} refusée.")
    }

    fun appAcceptJob(jobId: String) {
        val cur = _gameState.value
        val job = _catalogs.value.appsCatalog.jobs.firstOrNull { it.id == jobId } ?: return
        if (jobId in cur.completedJobIds) return
        var next = EmpireEngine.addFinanceEntry(cur, "Mission ${job.company}", "contract", job.budget)
        next = next.copy(completedJobIds = next.completedJobIds + jobId)
        commitGame(next, "Opportunité validée (+${Lot1Catalog.formatCurrencyEuro(job.budget)}) !")
    }

    fun appSignBrand(brandId: String) {
        val cur = _gameState.value
        val b = _catalogs.value.appsCatalog.brands.firstOrNull { it.id == brandId } ?: return
        if (brandId in cur.signedBrandIds) return
        val finalPayout = (b.budget * CareerEcosystemEngine.getAgencyDealMult(cur)).roundToLong()
        var next = MarketEngine.recordTransaction(
            state = cur,
            label = "Contrat ${b.name}",
            category = "brand",
            amount = finalPayout,
            origin = b.name,
            recipient = cur.artist.stageName,
            eventId = "brand_$brandId",
            applyTaxOrFee = true,
            system = "AllBrand"
        )
        next = next.copy(
            signedBrandIds = next.signedBrandIds + brandId,
            artist = next.artist.copy(
                fame = (next.artist.fame + 4).coerceIn(0, 100),
                hype = (next.artist.hype + 5).coerceIn(0, 100)
            )
        )
        val netCredited = next.artist.cash - cur.artist.cash
        commitGame(next, "Ambassadeur ${b.name} (+${Lot1Catalog.formatCurrencyEuro(netCredited)} net) !")
    }

    fun appCreateOwnedBrand(name: String, sector: String, tagline: String) {
        val cur = _gameState.value
        val launchCost = 2500L
        if (cur.artist.cash < launchCost) {
            _uiState.update { it.copy(feedbackBanner = "Il faut 2 500 € pour créer une marque propre.") }
            return
        }
        val cleanName = name.trim().ifBlank { "Studio ${cur.artist.stageName}" }
        val brand = OwnedBrandRecord(
            id = "ob_${UUID.randomUUID().toString().take(6)}",
            name = cleanName,
            sector = sector.ifBlank { "Mode" },
            tagline = tagline.trim().ifBlank { "Capsule officielle." },
            value = 18000L + cur.artist.fame * 400L,
            totalRevenue = 0L,
            collections = listOf("Drop 01 · Lancement"),
            accentHex = listOf("#F43F5E", "#8B5CF6", "#0EA5E9", "#10B981", "#F59E0B").random()
        )
        var next = EmpireEngine.addFinanceEntry(cur, "Création marque $cleanName", "brand", -launchCost)
        next = next.copy(
            ownedBrands = listOf(brand) + next.ownedBrands,
            artist = next.artist.copy(fame = (next.artist.fame + 3).coerceIn(0, 100))
        )
        commitGame(next, "Marque « $cleanName » créée (-2 500 €) !")
    }

    fun appAddBrandCollection(brandId: String, colName: String) {
        val cur = _gameState.value
        val clean = colName.trim()
        if (clean.isBlank()) return
        val revenue = max(650L, (cur.artist.fans / 14L) + Random.nextLong(400, 1800))
        var next = EmpireEngine.addFinanceEntry(cur, "Drop « $clean »", "brand", revenue)
        next = next.copy(
            ownedBrands = next.ownedBrands.map { b ->
                if (b.id == brandId) b.copy(
                    collections = b.collections + clean,
                    totalRevenue = b.totalRevenue + revenue,
                    value = b.value + revenue
                ) else b
            },
            artist = next.artist.copy(hype = (next.artist.hype + 3).coerceIn(0, 100))
        )
        commitGame(next, "Collection « $clean » lancée (+${Lot1Catalog.formatCurrencyEuro(revenue)}) !")
    }

    fun appLaunchBrandCampaign(brandName: String, channel: String, cost: Long) {
        val cur = _gameState.value
        val safeCost = cost.coerceAtLeast(300L)
        if (cur.artist.cash < safeCost) {
            _uiState.update { it.copy(feedbackBanner = "Budget insuffisant (${Lot1Catalog.formatCurrencyEuro(safeCost)} requis).") }
            return
        }
        val roi = 1.25 + (cur.artist.hype / 220.0) + Random.nextDouble(0.05, 0.65)
        val revenue = (safeCost * roi).roundToLong()
        val hypeGain = max(3, (safeCost / 500L).toInt().coerceAtMost(12))
        val camp = BrandCampaignRecord(
            id = "cmp_${UUID.randomUUID().toString().take(6)}",
            brandName = brandName,
            title = "Campagne $channel",
            channel = channel,
            cost = safeCost,
            revenue = revenue,
            hypeGain = hypeGain,
            dayOffset = cur.artist.dayOffset
        )
        var next = EmpireEngine.addFinanceEntry(cur, "Campagne $brandName ($channel)", "promo", -safeCost)
        next = EmpireEngine.addFinanceEntry(next, "Ventes campagne $brandName", "brand", revenue)
        next = next.copy(
            brandCampaigns = listOf(camp) + next.brandCampaigns,
            artist = next.artist.copy(hype = (next.artist.hype + hypeGain).coerceIn(0, 100))
        )
        commitGame(next, "Campagne $channel : +${Lot1Catalog.formatCurrencyEuro(revenue - safeCost)} net !")
    }

    fun appToggleLikePost(postId: String) {
        val cur = _gameState.value
        val already = postId in cur.likedPostIds
        val nextLiked = if (already) cur.likedPostIds - postId else cur.likedPostIds + postId
        val delta = if (already) -1 else 1
        val next = cur.copy(
            likedPostIds = nextLiked,
            socialPosts = cur.socialPosts.map { if (it.id == postId) it.copy(likes = (it.likes + delta).coerceAtLeast(0)) else it },
            allTokVideos = cur.allTokVideos.map { if (it.id == postId) it.copy(likes = (it.likes + delta).coerceAtLeast(0)) else it }
        )
        FirebaseRtdbRepository.togglePostLike(postId, cur.playerId, !already)
        commitGame(next, null)
    }

    fun appToggleRepost(postId: String) {
        val cur = _gameState.value
        val already = postId in cur.repostedPostIds
        val nextReposts = if (already) cur.repostedPostIds - postId else cur.repostedPostIds + postId
        val delta = if (already) -1 else 1
        val next = cur.copy(
            repostedPostIds = nextReposts,
            socialPosts = cur.socialPosts.map { if (it.id == postId) it.copy(reposts = (it.reposts + delta).coerceAtLeast(0)) else it }
        )
        FirebaseRtdbRepository.togglePostRepost(postId, cur.playerId, !already)
        commitGame(next, if (!already) "Republication partagée !" else null)
    }

    fun appToggleBookmarkPost(postId: String) {
        val cur = _gameState.value
        val already = postId in cur.bookmarkedPostIds
        val nextBookmarks = if (already) cur.bookmarkedPostIds - postId else cur.bookmarkedPostIds + postId
        commitGame(cur.copy(bookmarkedPostIds = nextBookmarks), if (!already) "Ajouté aux favoris." else "Retiré des favoris.")
    }

    fun appAddComment(postId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val cur = _gameState.value
        val handle = "@${cur.artist.stageName.lowercase().replace(" ", "")}"
        val item = SocialCommentRecord(
            id = "cmt_${System.nanoTime()}",
            authorName = cur.artist.stageName,
            authorHandle = handle,
            text = clean,
            likes = 1,
            timeLabel = "À l'instant",
            isPlayer = true
        )
        val next = cur.copy(
            socialPosts = cur.socialPosts.map {
                if (it.id == postId) it.copy(comments = it.comments + 1, commentItems = it.commentItems + item) else it
            },
            allTokVideos = cur.allTokVideos.map {
                if (it.id == postId) it.copy(comments = it.comments + 1, commentItems = it.commentItems + item) else it
            }
        )
        FirebaseRtdbRepository.addPostComment(postId, item)
        commitGame(next, "Commentaire publié.")
    }

    fun appPostGramStory(caption: String) {
        val cur = _gameState.value
        val clean = caption.trim().ifBlank { "Backstage studio !" }
        val story = AllGramStoryRecord(
            id = "gst_p_${UUID.randomUUID().toString().take(6)}",
            authorName = cur.artist.stageName,
            authorHandle = "@${cur.artist.stageName.lowercase().replace(" ", "")}",
            isPlayer = true,
            caption = clean,
            accentHex = "#EC4899",
            viewed = false,
            timeLabel = "À l'instant"
        )
        val next = cur.copy(
            allGramStories = listOf(story) + cur.allGramStories,
            artist = cur.artist.copy(hype = (cur.artist.hype + 2).coerceIn(0, 100))
        )
        commitGame(next, "Story AllGram publiée !")
    }

    fun appToggleFollow(handle: String) {
        if (handle.isBlank()) return
        val cur = _gameState.value
        val already = handle in cur.followedHandles
        val nextSet = if (already) cur.followedHandles - handle else cur.followedHandles + handle
        FirebaseRtdbRepository.syncArtistFollow(cur.playerId, handle, !already)
        commitGame(cur.copy(followedHandles = nextSet), if (!already) "Abonné à $handle." else "Désabonné de $handle.")
    }

    fun appUpdateBio(bio: String) {
        val clean = bio.trim().take(160)
        commitGame(_gameState.value.copy(socialBio = clean), "Biographie mise à jour.")
    }

    fun appPublishTokVideo(caption: String, soundTitle: String, hashtag: String) {
        val cur = _gameState.value
        val cleanCap = caption.trim().ifBlank { "Extrait exclusif en direct du studio !" }
        val cleanSound = soundTitle.trim().ifBlank { "Son original · ${cur.artist.stageName}" }
        val cleanTag = hashtag.trim().ifBlank { "#AllTokMusic" }
        val baseLikes = max(45, ((cur.artist.fans / 10L) + Random.nextLong(25, 320)).toInt())
        val views = max(320, baseLikes * 18)
        val videoId = "tok_p_${UUID.randomUUID().toString().take(6)}"
        val video = AllTokVideoRecord(
            id = videoId,
            authorName = cur.artist.stageName,
            authorHandle = "@${cur.artist.stageName.lowercase().replace(" ", "")}",
            verified = cur.artist.fame >= 25,
            isPlayer = true,
            caption = cleanCap,
            soundTitle = cleanSound,
            soundArtist = cur.artist.stageName,
            soundUses = max(12, baseLikes / 5),
            category = "Pour toi",
            hashtag = cleanTag,
            likes = baseLikes,
            comments = max(3, baseLikes / 12),
            shares = max(5, baseLikes / 9),
            accentHex = "#8B5CF6",
            secondaryHex = "#EC4899",
            durationSec = Random.nextInt(15, 35)
        )
        val (withAud, subsGain, fanGain) = AudienceEngine.applySocialPublication(
            state = cur.copy(allTokVideos = listOf(video) + cur.allTokVideos),
            platform = "alltok",
            views = views,
            likes = baseLikes,
            hypeBonus = 4,
            cause = "Vidéo AllTok"
        )
        FirebaseRtdbRepository.syncSoundTrend(videoId, cleanSound, video.soundUses, "Pour toi")
        commitGame(withAud, "Vidéo AllTok publiée (+$subsGain abonnés · +$fanGain fans) !")
    }

    fun appToggleFavoriteSong(songId: String) {
        val cur = _gameState.value
        val already = songId in cur.favoriteSongIds
        val nextFavs = if (already) cur.favoriteSongIds - songId else cur.favoriteSongIds + songId
        commitGame(cur.copy(favoriteSongIds = nextFavs), if (!already) "Titre ajouté aux favoris." else "Retiré des favoris.")
    }

    fun appCreatePlaylist(name: String, desc: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val pl = AlltifyPlaylistRecord(
            id = "pl_${UUID.randomUUID().toString().take(6)}",
            name = clean,
            description = desc.trim().ifBlank { "Playlist personnalisée." },
            songIds = emptyList(),
            accentHex = listOf("#10B981", "#8B5CF6", "#EC4899", "#0EA5E9", "#F59E0B").random(),
            isUserCreated = true
        )
        commitGame(_gameState.value.copy(userPlaylists = listOf(pl) + _gameState.value.userPlaylists), "Playlist « $clean » créée !")
    }

    fun appDeletePlaylist(playlistId: String) {
        val next = _gameState.value.copy(userPlaylists = _gameState.value.userPlaylists.filterNot { it.id == playlistId })
        commitGame(next, "Playlist supprimée.")
    }

    fun appAddSongToPlaylist(playlistId: String, songId: String) {
        val next = _gameState.value.copy(
            userPlaylists = _gameState.value.userPlaylists.map { pl ->
                if (pl.id == playlistId && songId !in pl.songIds) pl.copy(songIds = pl.songIds + songId) else pl
            }
        )
        commitGame(next, "Titre ajouté à la playlist.")
    }

    fun appToggleSaveArticle(articleId: String) {
        val cur = _gameState.value
        val already = articleId in cur.savedArticleIds
        val nextSaved = if (already) cur.savedArticleIds - articleId else cur.savedArticleIds + articleId
        commitGame(cur.copy(savedArticleIds = nextSaved), if (!already) "Article sauvegardé." else "Article retiré.")
    }

    fun appMarkArticleRead(articleId: String) {
        val cur = _gameState.value
        if (articleId in cur.readArticleIds) return
        commitGame(cur.copy(readArticleIds = cur.readArticleIds + articleId), null)
    }

    fun appPostSnap(caption: String, filterId: String, sticker: String, mediaUri: String = "") {
        val cur = _gameState.value
        val views = max(45, ((cur.artist.fans / 8L) + Random.nextLong(20, 260)).toInt())
        val story = SnapStoryRecord(
            id = "snp_${UUID.randomUUID().toString().take(6)}",
            authorName = cur.artist.stageName,
            caption = caption,
            filterId = filterId,
            sticker = sticker,
            views = views,
            dayOffset = cur.artist.dayOffset,
            mediaUri = mediaUri
        )
        val next = cur.copy(
            snapStories = listOf(story) + cur.snapStories,
            artist = cur.artist.copy(hype = (cur.artist.hype + 2).coerceIn(0, 100))
        )
        commitGame(next, "Story Snap Starz publiée ($views vues) !")
    }

    fun appGptNewThread(title: String) {
        val cur = _gameState.value
        val clean = title.trim().ifBlank { "Session ${cur.gptThreads.size + 1}" }
        val thread = AllGptThreadRecord(
            id = "gpt_${UUID.randomUUID().toString().take(6)}",
            title = clean,
            createdDay = cur.artist.dayOffset,
            messages = listOf(
                AllGptMessageRecord(
                    id = "gm_${System.nanoTime()}",
                    fromPlayer = false,
                    dataSummary = "Cash ${Lot1Catalog.formatCurrencyEuro(cur.artist.cash)} · Fans ${Lot1Catalog.formatCompactNumber(cur.artist.fans)} · Hype ${cur.artist.hype}%",
                    text = "Nouvelle discussion ouverte. Pose une question sur tes sorties, AllCharts, AllTicket ou ta réputation.",
                    timeLabel = "Jour ${cur.artist.dayOffset + 1}"
                )
            )
        )
        commitGame(cur.copy(gptThreads = listOf(thread) + cur.gptThreads), "Nouvelle conversation All GPT créée.")
    }

    fun appGptSendPrompt(threadId: String, prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        val cur = _gameState.value
        val userMsg = AllGptMessageRecord(
            id = "gp_${System.nanoTime()}",
            fromPlayer = true,
            text = clean,
            timeLabel = "Maintenant"
        )
        val replyMsg = AllGptMessageRecord(
            id = "gr_${System.nanoTime()}",
            fromPlayer = false,
            dataSummary = "Cash ${Lot1Catalog.formatCurrencyEuro(cur.artist.cash)} · Fans ${Lot1Catalog.formatCompactNumber(cur.artist.fans)} · ${cur.songs.count { it.released }} titre(s) sortis · ${cur.artist.concertsPlayed} show(s)",
            text = ChatAiEngine.buildAllGptAnswer(clean, cur),
            timeLabel = "À l'instant"
        )
        val exists = cur.gptThreads.any { it.id == threadId }
        val updatedThreads = if (exists) {
            cur.gptThreads.map { t ->
                if (t.id == threadId) t.copy(messages = t.messages + userMsg + replyMsg) else t
            }
        } else {
            listOf(
                AllGptThreadRecord(
                    id = threadId.ifBlank { "gpt_${UUID.randomUUID().toString().take(6)}" },
                    title = clean.take(28),
                    createdDay = cur.artist.dayOffset,
                    messages = listOf(userMsg, replyMsg)
                )
            ) + cur.gptThreads
        }
        commitGame(cur.copy(gptThreads = updatedThreads), null)
    }

    fun chatSendMessage(contactId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val cur = _gameState.value
        val thread = cur.chatThreads.firstOrNull { it.contactId == contactId } ?: return
        val msgId = "m_${System.nanoTime()}"
        val userMsg = ChatMessageRecord(msgId, true, clean, "À l'instant")

        if (thread.archetype == "online_player" || contactId.startsWith("plr_")) {
            val pair = listOf(cur.playerId, contactId).sorted()
            val convId = "dm_${pair[0]}_${pair[1]}"
            FirebaseRtdbRepository.sendPrivateMessage(
                convId = convId,
                msgId = msgId,
                fromId = cur.playerId,
                toId = contactId,
                fromName = cur.artist.stageName,
                text = clean,
                timeLabel = "À l'instant"
            )
            if (!firebaseConvUnsubs.containsKey(convId)) {
                firebaseConvUnsubs[convId] = FirebaseRtdbRepository.subscribeMessages(convId) { msgs ->
                    mergeConversationMessages(convId, contactId, thread.contactName, msgs)
                }
            }
            val nextThreads = cur.chatThreads.map { t ->
                if (t.contactId == contactId) {
                    t.copy(unreadCount = 0, messages = (t.messages + userMsg).takeLast(100))
                } else t
            }
            commitGame(cur.copy(chatThreads = nextThreads), null)
        } else {
            val (replyText, relGain) = ChatAiEngine.buildContextualReply(thread.contactName, thread.archetype, clean, cur)
            val replyMsg = ChatMessageRecord("r_${System.nanoTime()}", false, replyText, "À l'instant")
            val nextThreads = cur.chatThreads.map { t ->
                if (t.contactId == contactId) {
                    t.copy(
                        relationship = (t.relationship + relGain).coerceIn(0, 100),
                        unreadCount = 0,
                        messages = (t.messages + userMsg + replyMsg).takeLast(100)
                    )
                } else t
            }
            commitGame(cur.copy(chatThreads = nextThreads), null)
        }
    }

    fun chatSendAllCordMessage(channelId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val cur = _gameState.value
        val playerMsg = AllCordMessageRecord(
            id = "acm_${System.nanoTime()}",
            channelId = channelId,
            senderName = cur.artist.stageName,
            senderIsPlayer = true,
            text = clean,
            timeLabel = "Maintenant"
        )
        val responder = when (channelId) {
            "room_collab" -> "Nino B. (Prod)" to "collab"
            "room_beats", "room_feedback" -> "Kylian O." to "producer"
            "room_tour" -> "AllTicket Ops" to "manager"
            else -> "Mila Vance" to "artist"
        }
        val (replyText, _) = ChatAiEngine.buildContextualReply(responder.first, responder.second, clean, cur)
        val replyMsg = AllCordMessageRecord(
            id = "acr_${System.nanoTime()}",
            channelId = channelId,
            senderName = responder.first,
            senderIsPlayer = false,
            text = replyText,
            timeLabel = "À l'instant"
        )
        val nextMsgs = (cur.allCordMessages + playerMsg + replyMsg).takeLast(120)
        commitGame(cur.copy(allCordMessages = nextMsgs), null)
    }

    fun updateAvatar3d(cfg: Avatar3dConfig) {
        commitGame(_gameState.value.copy(avatar3d = cfg), null)
    }

    fun updateGraphicsSettings(gfx: GraphicsSettingsState) {
        commitGame(_gameState.value.copy(graphicsSettings = gfx), "Moteur graphique mis à jour (${gfx.mode.uppercase()}).")
    }

    fun setAppLanguage(code: String) {
        val clean = code.trim().lowercase().ifBlank { "fr" }
        commitGame(_gameState.value.copy(appLanguage = clean), "Langue mise à jour : ${clean.uppercase()}.")
    }

    fun updateArtistIdentity(stageName: String, genreId: String, bio: String) {
        val cur = _gameState.value
        val cleanName = stageName.trim().ifBlank { cur.artist.stageName }.take(28)
        val cleanGenre = genreId.trim().ifBlank { cur.artist.genreId }
        val cleanBio = bio.trim().take(180)
        val next = cur.copy(
            artist = cur.artist.copy(stageName = cleanName, genreId = cleanGenre),
            socialBio = cleanBio
        )
        commitGame(next, "Identité de l'artiste sauvegardée : $cleanName.")
    }

    fun hirePublicist() {
        val cur = _gameState.value
        if (cur.artist.hiredStaffIds.contains("publicist")) {
            _uiState.update { it.copy(feedbackBanner = "Ton Attaché de Presse est déjà actif.") }
            return
        }
        val cost = MarketEngine.scaleCostForDifficulty(cur, 2500L)
        if (cur.artist.cash < cost) {
            _uiState.update { it.copy(feedbackBanner = "Budget insuffisant (${Lot1Catalog.formatCurrencyEuro(cost)} requis pour recruter l'Attaché de Presse).") }
            return
        }
        var next = MarketEngine.recordTransaction(
            state = cur,
            label = "Recrutement Attaché de Presse",
            category = "salary",
            amount = -cost,
            origin = "Compte Artiste",
            recipient = "Attaché de Presse",
            system = "CoreEngine"
        )
        next = next.copy(
            artist = next.artist.copy(
                hiredStaffIds = next.artist.hiredStaffIds + "publicist",
                reputation = (next.artist.reputation + 5).coerceIn(0, 100)
            )
        )
        commitGame(next, "Attaché de Presse recruté (-${Lot1Catalog.formatCurrencyEuro(cost)} · +5 Réputation) !")
    }

    // StarzMerch, StarzLuxe & StarzAgency actions
    fun appLaunchMerchDrop(
        itemType: String,
        linkedProjectId: String,
        linkedProjectTitle: String,
        qualityTier: String,
        unitPrice: Long
    ) {
        val res = CareerEcosystemEngine.launchMerchDrop(
            state = _gameState.value,
            itemType = itemType,
            linkedProjectId = linkedProjectId,
            linkedProjectTitle = linkedProjectTitle,
            qualityTier = qualityTier,
            unitPrice = unitPrice
        )
        commitGame(res.state, res.message)
    }

    fun appBuyLuxuryAsset(catalogId: String) {
        val res = CareerEcosystemEngine.buyLuxuryAsset(_gameState.value, catalogId)
        commitGame(res.state, res.message)
    }

    fun appSellLuxuryAsset(ownedId: String) {
        val res = CareerEcosystemEngine.sellLuxuryAsset(_gameState.value, ownedId)
        commitGame(res.state, res.message)
    }

    fun appSetPrimaryResidence(ownedId: String) {
        val res = CareerEcosystemEngine.setPrimaryResidence(_gameState.value, ownedId)
        commitGame(res.state, res.message)
    }

    fun appSignVipLuxuryBrand(vipId: String) {
        val res = CareerEcosystemEngine.signVipLuxuryBrand(_gameState.value, vipId)
        commitGame(res.state, res.message)
    }

    fun appRecruitAgencyStaff(candidateId: String) {
        val res = CareerEcosystemEngine.recruitStaffMember(_gameState.value, candidateId)
        commitGame(res.state, res.message)
    }

    fun appPromoteAgencyStaff(roleId: String) {
        val res = CareerEcosystemEngine.promoteStaffMember(_gameState.value, roleId)
        commitGame(res.state, res.message)
    }

    fun appFireAgencyStaff(roleId: String) {
        val res = CareerEcosystemEngine.fireStaffMember(_gameState.value, roleId)
        commitGame(res.state, res.message)
    }

    fun appRefreshAgencyCandidates() {
        val cur = _gameState.value
        val next = cur.copy(
            agencyCandidates = CareerEcosystemEngine.generateAgencyCandidates(cur.artist.dayOffset + Random.nextInt(1, 999))
        )
        commitGame(next, "Nouveaux profils de spécialistes chargés !")
    }
}

