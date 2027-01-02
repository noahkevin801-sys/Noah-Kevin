package com.allstarz.app.core.engine

import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.model.ActorMemoryProfile
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ArchiveEntry
import com.allstarz.app.core.model.AwardSeasonWinnerRecord
import com.allstarz.app.core.model.AwardWinRecord
import com.allstarz.app.core.model.CollabHistoryItem
import com.allstarz.app.core.model.CollabRequestRecord
import com.allstarz.app.core.model.DealOfferRecord
import com.allstarz.app.core.model.FanSegmentsState
import com.allstarz.app.core.model.GlobalSimulationState
import com.allstarz.app.core.model.MarketGenreState
import com.allstarz.app.core.model.NpcAlbumRecord
import com.allstarz.app.core.model.NpcArtistSimState
import com.allstarz.app.core.model.NpcSongRecord
import com.allstarz.app.core.model.NpcTourRecord
import com.allstarz.app.core.model.PopularityProfileState
import com.allstarz.app.core.model.RivalArtistState
import com.allstarz.app.core.model.SimulatedBrandState
import com.allstarz.app.core.model.SimulatedLabelState
import com.allstarz.app.core.model.SimulatedManagerState
import com.allstarz.app.core.model.SimulatedMediaOutletState
import com.allstarz.app.core.model.SimulatedProducerState
import com.allstarz.app.core.model.SimulatedRadioState
import com.allstarz.app.core.model.StreamNewsRecord
import com.allstarz.app.core.model.WorldCohortEntry
import com.allstarz.app.core.model.WorldCohortPoolState
import com.allstarz.app.ui.lot1.Lot1Catalog
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * GLOBAL INDUSTRY SIMULATION ENGINE 1.0 (100% Native Kotlin)
 * Central autonomous simulation orchestrating:
 * - Multi-tier NPC artist careers (writing, singles, albums, collabs, promos, tours, hiatus, comebacks)
 * - Autonomous Labels, Producers, Radios, Brands & Annual Award Ceremonies
 * - Unified Multi-dimensional Popularity & 4-tier Fan Segmentation (player + NPCs without bias)
 * - Real-time offline catch-up + in-game day/week progression
 */
object GlobalSimulationEngine {

    private const val MAX_SIMULATED_NPCS = 22
    private const val CATCHUP_MIN_ELAPSED_MS = 30L * 60L * 1000L // 30 min
    private const val CATCHUP_STEP_MS = 3L * 60L * 60L * 1000L     // 1 simulated day / 3h
    private const val MAX_CATCHUP_DAYS_PER_SYNC = 7

    private val SONG_TITLES_BY_GENRE = mapOf(
        "pop" to listOf("Éclat Solaire", "Horizon d’Or", "Néon Bleu", "Mirage Doux", "Étoile Libre", "Vitesse Lumière", "Après la Pluie", "Onde Claire", "Cœur Magnétique"),
        "rap" to listOf("Couronne Noire", "Béton Armé", "Sans Détour", "Minuit Sur Seine", "Zéro Limite", "Ligne Rouge", "Orage Urbain", "Trophée Sec", "Haut Niveau"),
        "urban" to listOf("Nuit Électrique", "Asphalte", "Mode Avion", "Dernier Étage", "Flamme Froide", "Vision Nocturne", "Impact", "Radar", "Pleine Lune"),
        "rnb" to listOf("Velours", "Sous Tes Yeux", "Minuit Tard", "Silhouettes", "Frisson", "Chaleur Douce", "Lueur", "Tout Bas", "Soupir"),
        "afro" to listOf("Solstice", "Soleil d’Accra", "Danse Libre", "Rythme d’Or", "Lagos Paris", "Coucher Rouge", "Tam-Tam", "Saison Chaude", "Escale"),
        "electro" to listOf("Pulse 909", "Nebula", "Hyperdrive", "Voltage", "Synthétique", "Ondes", "Orbit", "Eclipse FM", "Prisme"),
        "indie" to listOf("Verre Fumée", "Matin Calme", "Train de Nuit", "Jardin d’Hiver", "Poussière d’Or", "Echo Lointain", "Rive Gauche", "Brume", "Aurore")
    )

    private val ALBUM_TITLES = listOf(
        "Éclat Nocturne", "Empire Vol. 2", "Après Minuit", "Chrome & Velours",
        "L’Aube Nouvelle", "Nova Era", "Grand Angle", "Fréquences",
        "Archipel", "Polaris", "Haute Tension", "Saison III"
    )

    private val ROOKIE_NAMES = listOf(
        "Néo Rive", "Mina K", "Téo Lune", "Sacha Onde", "Inès Nuit",
        "Hugo Verre", "Klara B", "Liam Nord", "Zayn Sol", "Yuna Val"
    )

    fun ensureInitialized(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs
    ): AllStarzGameState {
        val sim = state.globalSimulation
        val existingNpcs = sim.npcArtists.toMutableMap()

        // Register any local NPC rivals not yet tracked in GlobalSimulationState
        // (Strictly exclude online multiplayer accounts starting with "plr_")
        val localRivals = state.rivals.filter { !it.id.startsWith("plr_") }
        val sortedByListeners = localRivals.sortedByDescending { it.monthlyListeners + it.fans * 2L }

        sortedByListeners.forEachIndexed { rankIdx, rival ->
            if (!existingNpcs.containsKey(rival.id)) {
                existingNpcs[rival.id] = buildInitialNpcState(
                    rival = rival,
                    rankIdx = rankIdx,
                    dayOffset = state.artist.dayOffset,
                    week = state.artist.weeksActive.coerceAtLeast(1)
                )
            }
        }

        // Labels
        val labels = if (sim.labels.isNotEmpty()) {
            sim.labels
        } else {
            buildInitialLabels(catalogs, existingNpcs)
        }

        // Attach labels back cleanly onto NPCs if just seeded
        val npcsWithLabels = existingNpcs.mapValues { (id, npc) ->
            val owningLabel = labels.firstOrNull { id in it.rosterArtistIds }
            if (owningLabel != null && npc.labelId == "independent") {
                npc.copy(labelId = owningLabel.id, labelName = owningLabel.name)
            } else npc
        }

        // Producers
        val producers = if (sim.producers.isNotEmpty()) {
            sim.producers
        } else {
            buildInitialProducers(catalogs)
        }

        // Radios
        val radios = if (sim.radios.isNotEmpty()) {
            sim.radios
        } else {
            buildInitialRadios(catalogs, npcsWithLabels.values.toList())
        }

        // Brands
        val brands = if (sim.brands.isNotEmpty()) {
            sim.brands
        } else {
            buildInitialBrands(catalogs)
        }

        // Managers (Tier 1-2 industry agents)
        val managers = if (sim.managers.isNotEmpty()) {
            sim.managers
        } else {
            buildInitialManagers(npcsWithLabels)
        }

        // Media Outlets (AllPress / AllRadio Editorial / Viral)
        val mediaOutlets = if (sim.mediaOutlets.isNotEmpty()) {
            sim.mediaOutlets
        } else {
            buildInitialMediaOutlets()
        }

        // Hybrid Tier-4 World Cohort Pool (2,800+ statistical background artists)
        val cohortPool = if (sim.worldCohortPool.cohorts.isNotEmpty()) {
            sim.worldCohortPool
        } else {
            buildInitialWorldCohortPool(state.artist.dayOffset)
        }

        val playerPop = computePlayerPopularity(state, sim.playerPopularity)
        val playerSegs = computePlayerFanSegments(state, playerPop)

        val now = System.currentTimeMillis()
        val nextSim = sim.copy(
            initialized = true,
            lastRealCatchupMs = if (sim.lastRealCatchupMs <= 0L) now else sim.lastRealCatchupMs,
            lastSimulatedDay = max(sim.lastSimulatedDay, state.artist.dayOffset),
            lastSimulatedWeek = max(sim.lastSimulatedWeek, state.artist.weeksActive.coerceAtLeast(1)),
            playerPopularity = playerPop,
            playerFanSegments = playerSegs,
            npcArtists = npcsWithLabels,
            labels = labels,
            producers = producers,
            radios = radios,
            brands = brands,
            managers = managers,
            mediaOutlets = mediaOutlets,
            worldCohortPool = cohortPool
        )

        val syncedState = syncSimulationBackToRivals(state.copy(globalSimulation = nextSim))
        return syncedState
    }

    /**
     * Hybrid Real-Time Catch-up when returning to the app or invoked by WorkManager.
     * Bounds progression to avoid runaway jumps while ensuring the world evolves naturally offline.
     */
    fun applyRealTimeElapsedCatchup(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<AllStarzGameState, Int> {
        var cur = ensureInitialized(state, catalogs)
        if (!cur.hasStartedCareer) {
            return cur.copy(
                globalSimulation = cur.globalSimulation.copy(lastRealCatchupMs = nowMs)
            ) to 0
        }

        val anchor = cur.globalSimulation.lastRealCatchupMs.takeIf { it > 0L }
            ?: cur.updatedAt.takeIf { it > 0L }
            ?: nowMs
        val elapsedMs = (nowMs - anchor).coerceAtLeast(0L)
        if (elapsedMs < CATCHUP_MIN_ELAPSED_MS) {
            return cur to 0
        }

        val catchupDays = ((elapsedMs / CATCHUP_STEP_MS).toInt().coerceAtLeast(1))
            .coerceAtMost(MAX_CATCHUP_DAYS_PER_SYNC)

        repeat(catchupDays) {
            val nextDay = cur.artist.dayOffset + 1
            val prevWeek = cur.artist.weeksActive.coerceAtLeast(1)
            val nextWeek = max(1, (nextDay / 7) + 1)

            cur = cur.copy(
                artist = cur.artist.copy(
                    dayOffset = nextDay,
                    weeksActive = nextWeek,
                    energy = (cur.artist.energy + 10).coerceAtMost(cur.artist.maxEnergy),
                    inspiration = (cur.artist.inspiration + 5).coerceAtMost(100)
                )
            )
            cur = StudioEngine.processScheduledReleases(cur)
            cur = DramaEngine.tickDay(cur)
            cur = AudienceEngine.tickDailyAudience(cur)
            cur = tickDay(cur, catalogs, isCatchup = true)

            if (nextWeek > prevWeek) {
                val dramaMult = DramaEngine.getStreamMultiplier(cur)
                val (afterStreams, _) = EmpireEngine.simulateWeeklyStreams(cur, dramaMult)
                cur = afterStreams
                cur = EmpireEngine.tickEmpireWeek(cur)
                cur = DramaEngine.tickWeek(cur)
                cur = tickWeek(cur, catalogs, isCatchup = true)
            }
            if (nextDay > 0 && nextDay % 30 == 0) {
                val livingCost = DifficultyEngine.fromGame(cur).monthlyLivingExpense
                cur = MarketEngine.recordTransaction(
                    state = cur,
                    label = "Frais de vie mensuels",
                    category = "life",
                    amount = -livingCost,
                    origin = "Gestion Artiste",
                    recipient = "Logement & Quotidien",
                    eventId = "living_m${nextDay / 30}",
                    system = "GlobalSimulationEngine"
                )
            }
            cur = CareerEcosystemEngine.processMonthlyBilling(cur)
        }

        cur = StatisticsIntegrityEngine.validateAndAuditState(cur).first

        val summary = "Pendant ton absence : +$catchupDays j simulé(s) · sorties PNJ, radios, labels & classements mis à jour."
        cur = cur.copy(
            globalSimulation = cur.globalSimulation.copy(
                lastRealCatchupMs = nowMs,
                totalBackgroundTicks = cur.globalSimulation.totalBackgroundTicks + catchupDays,
                lastBackgroundSyncSummary = summary
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "bg_catchup_$nowMs",
                    title = "Évolution autonome de l’industrie",
                    detail = summary,
                    dateLabel = "J${cur.artist.dayOffset + 1}",
                    category = "news",
                    deltaText = "+$catchupDays j"
                )
            ) + cur.streamNews).take(40)
        )
        cur = SocialUniverseEngine.recordChartSnapshot(cur)
        return cur to catchupDays
    }

    /**
     * Daily Autonomous Simulation Tick.
     * Uses tiered execution: Tier 1 daily/frequent, Tier 2 periodic, Tier 3 aggregated drift.
     */
    fun tickDay(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs,
        isCatchup: Boolean = false
    ): AllStarzGameState {
        var cur = ensureInitialized(state, catalogs)
        val day = cur.artist.dayOffset
        val week = cur.artist.weeksActive.coerceAtLeast(1)

        val rng = Random(day * 7919L + week * 101L + cur.globalSimulation.totalWorldEventsEmitted + 17L)
        val diff = DifficultyEngine.fromGame(cur)
        val sim = cur.globalSimulation
        val nextNpcs = sim.npcArtists.toMutableMap()
        val labels = sim.labels.toMutableList()
        val producers = sim.producers.toMutableList()
        val radios = sim.radios.toMutableList()
        val brands = sim.brands.toMutableList()
        val managers = sim.managers.toMutableList()
        val mediaOutlets = sim.mediaOutlets.toMutableList()
        val headlines = sim.headlineLog.toMutableList()

        // Tick Tier-4 Hybrid World Cohort Pool (2,800+ background artists in O(cohorts))
        val nextCohortPool = tickWorldCohortPool(sim.worldCohortPool, day, diff.competitorAggressiveness, rng)

        // Sort NPCs dynamically to assign current simulation tiers
        val orderedNpcIds = nextNpcs.values
            .sortedByDescending { it.fanSegments.totalAudience() + it.popularity.compositeScore() * 1200L }
            .map { it.artistId }

        orderedNpcIds.forEachIndexed { idx, id ->
            val npc = nextNpcs[id] ?: return@forEachIndexed
            val dynamicTier = when {
                idx < 10 -> 1
                idx < 16 -> 2
                else -> 3
            }

            // Tier 3: lightweight aggregate drift only
            if (dynamicTier == 3 && day % 2 != 0) {
                nextNpcs[id] = npc.copy(tier = 3)
                return@forEachIndexed
            }

            var updatedNpc = npc.copy(tier = dynamicTier)

            // Handle hiatus & comeback cycle
            if (updatedNpc.lifecycleStatus == "hiatus") {
                val cooledPop = updatedNpc.popularity.copy(
                    currentAttention = (updatedNpc.popularity.currentAttention - 1).coerceAtLeast(12)
                )
                updatedNpc = updatedNpc.copy(popularity = cooledPop)
                if (day >= updatedNpc.hiatusUntilDay) {
                    val comebackPop = updatedNpc.popularity.copy(
                        currentAttention = (updatedNpc.popularity.currentAttention + 22).coerceAtMost(96),
                        notoriety = (updatedNpc.popularity.notoriety + 3).coerceAtMost(100)
                    )
                    updatedNpc = updatedNpc.copy(
                        lifecycleStatus = "comeback",
                        popularity = comebackPop,
                        nextDecisionDay = day + 1
                    )
                    val rivalName = cur.rivals.firstOrNull { it.id == id }?.name ?: id
                    headlines.add(0, "J${day + 1} · $rivalName prépare un grand comeback !")
                    if (!isCatchup && rng.nextInt(100) < 60) {
                        cur = SocialUniverseEngine.appendAutoSocialPost(
                            state = cur,
                            platform = "allx",
                            authorName = rivalName,
                            authorHandle = cur.rivals.firstOrNull { it.id == id }?.handle ?: "@$id",
                            verified = comebackPop.notoriety >= 20,
                            text = "Silence terminé. Retour en studio cette semaine, nouveau chapitre imminent.",
                            hashtag = "#Comeback",
                            fansCount = updatedNpc.fanSegments.totalCommitted(),
                            category = "Musique"
                        )
                    }
                }
                nextNpcs[id] = updatedNpc
                return@forEachIndexed
            }

            // Daily touring step for touring NPCs
            val tour = updatedNpc.activeTour
            if (tour != null && tour.active && tour.showsRemaining > 0) {
                val cities = catalogs.worldVenues.cities
                val city = if (cities.isNotEmpty()) cities[rng.nextInt(cities.size)] else null
                val capacity = (1800 + updatedNpc.popularity.notoriety * 260).coerceIn(800, 42000)
                val fillFactor = (0.48 + (updatedNpc.popularity.fanLoyalty / 180.0) + (updatedNpc.popularity.currentAttention / 260.0) + rng.nextDouble(-0.08, 0.12))
                    .coerceIn(0.35, 1.0)
                val sold = (capacity * fillFactor).roundToInt()
                val avgPrice = (34 + updatedNpc.popularity.notoriety * 0.65).roundToInt()
                val showGross = sold.toLong() * avgPrice.toLong()
                val remaining = tour.showsRemaining - 1
                val updatedTour = tour.copy(
                    active = remaining > 0,
                    showsRemaining = remaining,
                    totalShowsPlayed = tour.totalShowsPlayed + 1,
                    currentCity = city?.name ?: tour.currentCity,
                    ticketsSoldTotal = tour.ticketsSoldTotal + sold,
                    grossRevenue = tour.grossRevenue + showGross
                )
                val fanGain = max(20L, (sold * 0.08).roundToLong())
                updatedNpc = updatedNpc.copy(
                    activeTour = updatedTour,
                    lifecycleStatus = if (remaining > 0) "touring" else "active",
                    budgetCash = updatedNpc.budgetCash + (showGross * 0.55).roundToLong(),
                    fanSegments = updatedNpc.fanSegments.copy(
                        regularFans = updatedNpc.fanSegments.regularFans + (fanGain * 0.65).roundToLong(),
                        loyalFans = updatedNpc.fanSegments.loyalFans + (fanGain * 0.35).roundToLong()
                    ),
                    popularity = updatedNpc.popularity.copy(
                        internationalReach = (updatedNpc.popularity.internationalReach + if (tour.scope == "world") 1 else 0).coerceAtMost(100),
                        fanLoyalty = (updatedNpc.popularity.fanLoyalty + 1).coerceAtMost(100)
                    )
                )
                if (sold >= 15000 && !isCatchup && rng.nextInt(100) < 40) {
                    val rName = cur.rivals.firstOrNull { it.id == id }?.name ?: tour.artistName
                    cur = SocialUniverseEngine.appendAutoGramStory(
                        state = cur,
                        authorName = rName,
                        authorHandle = cur.rivals.firstOrNull { it.id == id }?.handle ?: "@$id",
                        caption = "Sold out à ${updatedTour.currentCity} ($sold fans) !"
                    )
                }
            }

            // Daily organic streams for active NPC songs (tracked in accruedWeekStreams so weekly ticks never double-count)
            updatedNpc = applyDailyNpcSongStreams(updatedNpc, cur.empire.marketGenres, diff.competitorAggressiveness, rng)

            // Decision window check
            val cadence = when (dynamicTier) {
                1 -> 2
                2 -> 4
                else -> 6
            }
            if (day >= updatedNpc.nextDecisionDay) {
                val decisionRes = executeNpcDecision(
                    state = cur,
                    npc = updatedNpc,
                    allNpcs = nextNpcs,
                    labels = labels,
                    producers = producers,
                    catalogs = catalogs,
                    day = day,
                    week = week,
                    isCatchup = isCatchup,
                    rng = rng
                )
                cur = decisionRes.state
                updatedNpc = decisionRes.npc
                decisionRes.headline?.let { headlines.add(0, it) }
                updatedNpc = updatedNpc.copy(
                    nextDecisionDay = day + cadence + rng.nextInt(0, 3)
                )
            }

            // Recompute unified popularity profile & fan segments for this NPC
            updatedNpc = refreshNpcPopularityAndFans(updatedNpc, day)
            nextNpcs[id] = updatedNpc
        }

        // Autonomous Radio Programming rotation (all 12 stations)
        val radioResult = runAutonomousRadioProgramming(
            state = cur,
            npcs = nextNpcs,
            radios = radios,
            day = day,
            isCatchup = isCatchup,
            rng = rng
        )
        cur = radioResult.state

        // Autonomous Label Scouting & Player/NPC Contract Equity (every 2 days)
        if (day % 2 == 0) {
            val labelResult = runAutonomousLabels(
                state = cur,
                npcs = nextNpcs,
                labels = labels,
                managers = managers,
                day = day,
                week = week,
                isCatchup = isCatchup,
                rng = rng
            )
            cur = labelResult.state
            labelResult.headline?.let { headlines.add(0, it) }
        }

        // Autonomous Managers & Media Outlets (every 2 days)
        if (day % 2 == 1) {
            runAutonomousManagers(nextNpcs, managers, day, rng)?.let { headlines.add(0, it) }
            val mediaRes = runAutonomousMediaOutlets(cur, nextNpcs, mediaOutlets, day, isCatchup, rng)
            cur = mediaRes.state
            mediaRes.headline?.let { headlines.add(0, it) }
        }

        // Autonomous Brand Sponsorships (every 3 days)
        if (day % 3 == 0) {
            val brandRes = runAutonomousBrands(
                state = cur,
                npcs = nextNpcs,
                brands = brands,
                day = day,
                rng = rng
            )
            cur = brandRes
        }

        // Recompute player's unified multi-dimensional popularity & fan segments cleanly (zero bias)
        val nextPlayerPop = computePlayerPopularity(cur, sim.playerPopularity)
        val nextPlayerFans = computePlayerFanSegments(cur, nextPlayerPop)

        // Update market genre dynamics organically from actual active hits + Tier-4 cohort trends
        val nextGenres = computeAutonomousMarketGenres(cur.empire.marketGenres, nextNpcs.values, nextCohortPool, cur, week)

        cur = cur.copy(
            empire = cur.empire.copy(marketGenres = nextGenres),
            globalSimulation = cur.globalSimulation.copy(
                lastSimulatedDay = day,
                lastSimulatedWeek = week,
                playerPopularity = nextPlayerPop,
                playerFanSegments = nextPlayerFans,
                npcArtists = nextNpcs,
                labels = labels,
                producers = producers,
                radios = radios,
                brands = brands,
                managers = managers,
                mediaOutlets = mediaOutlets,
                worldCohortPool = nextCohortPool,
                headlineLog = headlines.take(30)
            )
        )

        return syncSimulationBackToRivals(cur)
    }

    /**
     * Weekly Autonomous Industry Tick:
     * - Full weekly song & album lifecycle updates for all NPCs
     * - Label royalties, advances & marketing allocations
     * - New rookie debut artists starting strictly from 0 fame / 0 popularity
     * - Annual Autonomous Award Ceremonies with impartial nominees & winners
     */
    fun tickWeek(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs,
        isCatchup: Boolean = false
    ): AllStarzGameState {
        var cur = ensureInitialized(state, catalogs)
        val day = cur.artist.dayOffset
        val week = cur.artist.weeksActive.coerceAtLeast(1)
        val rng = Random(week * 9973L + day * 31L + 53L)
        val diff = DifficultyEngine.fromGame(cur)
        val sim = cur.globalSimulation
        val nextNpcs = sim.npcArtists.toMutableMap()
        val labels = sim.labels.toMutableList()
        val headlines = sim.headlineLog.toMutableList()
        var cohortPool = sim.worldCohortPool

        // 1. Weekly streaming & album sales lifecycle for every NPC (anti-double-counting settlement)
        nextNpcs.keys.toList().forEach { id ->
            val npc = nextNpcs[id] ?: return@forEach
            val owningLabel = labels.indexOfFirst { id in it.rosterArtistIds }
            val labelObj = if (owningLabel >= 0) labels[owningLabel] else null
            val marketingMult = if (labelObj != null) 1.0 + (labelObj.prestige / 280.0) else 1.0

            var npcWeeklyStreams = 0L
            val updatedSongs = npc.songs.map { song ->
                val ageWeeks = max(1, week - song.releaseWeek + 1)
                val nextPhase = when {
                    song.viralScore >= 82 && ageWeeks > 8 -> "redecouverte"
                    ageWeeks <= 1 -> "sortie"
                    ageWeeks <= 4 -> "croissance"
                    ageWeeks <= 7 -> "pic"
                    ageWeeks <= 15 -> "stabilisation"
                    else -> "declin"
                }
                val phaseMult = when (nextPhase) {
                    "sortie" -> 1.15
                    "croissance" -> 1.38
                    "pic" -> 1.56
                    "stabilisation" -> 0.92
                    "redecouverte" -> 1.28
                    else -> 0.52
                }
                val flopMult = if (song.isFlop) 0.48 else if (song.isBreakout) 1.42 else 1.0
                val demandBase = (song.quality * 16.0) +
                    (npc.fanSegments.totalCommitted() * 0.46) +
                    (npc.popularity.currentAttention * 26.0) +
                    (song.radioAirplay * 0.08)
                val targetWeekStreams = max(
                    80L,
                    (demandBase * phaseMult * flopMult * marketingMult * diff.competitorAggressiveness * rng.nextDouble(0.84, 1.18)).roundToLong()
                )
                // Reconcile against already-accrued daily streams so streams are NEVER double-counted!
                val remainingDelta = max(0L, targetWeekStreams - song.accruedWeekStreams)
                val effectiveWeekStreams = max(song.accruedWeekStreams, targetWeekStreams)
                npcWeeklyStreams += effectiveWeekStreams
                val nextTotal = song.totalStreams + remainingDelta
                val nextUnique = min(nextTotal, song.uniqueListeners + max(1L, (remainingDelta * 0.52).roundToLong()))
                val nextRecurrent = min(nextUnique, song.recurrentListeners + max(0L, (remainingDelta * 0.22).roundToLong()))
                val wSales = max(2L, effectiveWeekStreams / 135L)
                song.copy(
                    weeklyStreams = effectiveWeekStreams,
                    totalStreams = nextTotal,
                    uniqueListeners = nextUnique,
                    recurrentListeners = nextRecurrent,
                    accruedWeekStreams = 0L,
                    digitalSales = song.digitalSales + wSales,
                    lifecyclePhase = nextPhase,
                    certification = EmpireEngine.getCertificationLevel(nextTotal),
                    viralScore = (song.viralScore - if (ageWeeks > 6) 4 else 1).coerceIn(5, 100)
                )
            }.sortedByDescending { it.weeklyStreams }.take(18) // keep catalog bounded cleanly

            val updatedAlbums = npc.albums.map { alb ->
                val tracks = updatedSongs.filter { it.id in alb.songIds || it.albumId == alb.id }
                val albWeekly = if (tracks.isNotEmpty()) tracks.sumOf { it.weeklyStreams } else max(1500L, npcWeeklyStreams / 2L)
                val albSales = max(20L, albWeekly / 115L)
                alb.copy(
                    weeklyStreams = albWeekly,
                    totalStreams = alb.totalStreams + albWeekly,
                    salesCount = alb.salesCount + albSales
                )
            }

            // Label share vs artist net revenue
            val grossRoy = (npcWeeklyStreams * EmpireEngine.STREAM_RATE_EURO).roundToLong()
            val labelCutPct = labelObj?.royaltySharePct ?: 0
            val labelCut = (grossRoy * (labelCutPct / 100.0)).roundToLong()
            val artistNet = (grossRoy - labelCut).coerceAtLeast(0L)
            if (labelObj != null && owningLabel >= 0) {
                labels[owningLabel] = labelObj.copy(
                    treasury = labelObj.treasury + labelCut - (labelObj.marketingBudgetWeekly / max(1, labelObj.rosterArtistIds.size)),
                    totalRevenue = labelObj.totalRevenue + labelCut
                )
            }

            val audienceGrow = max(15L, (npcWeeklyStreams / 520L) + if (npc.lifecycleStatus == "touring") 80L else 0L)
            val updatedSegs = npc.fanSegments.copy(
                casualListeners = max(npcWeeklyStreams / 3L, (npc.fanSegments.casualListeners * 0.92 + audienceGrow * 2).roundToLong()),
                regularFans = npc.fanSegments.regularFans + (audienceGrow * 0.65).roundToLong(),
                loyalFans = npc.fanSegments.loyalFans + (audienceGrow * 0.28).roundToLong(),
                superfans = npc.fanSegments.superfans + (audienceGrow * 0.07).roundToLong()
            )

            nextNpcs[id] = refreshNpcPopularityAndFans(
                npc.copy(
                    budgetCash = (npc.budgetCash + artistNet).coerceAtLeast(500L),
                    songs = updatedSongs,
                    albums = updatedAlbums,
                    fanSegments = updatedSegs
                ),
                day
            )
        }

        // 2. Spawn authentic emerging rookie artists from Tier-4 cohort pool starting strictly at 0 fame / 0 popularity
        val localCount = cur.rivals.count { !it.id.startsWith("plr_") }
        if (localCount < MAX_SIMULATED_NPCS && rng.nextDouble() < 0.28) {
            val existingNames = cur.rivals.map { it.name.lowercase() }.toSet()
            val rookieName = ROOKIE_NAMES.firstOrNull { it.lowercase() !in existingNames }
            if (rookieName != null) {
                val handle = "@" + rookieName.lowercase().replace(Regex("[^a-z0-9]"), "")
                val rookieId = "riv_${handle.drop(1)}"
                val hotCohort = cohortPool.cohorts.maxByOrNull { it.momentum }
                val genre = hotCohort?.genreId ?: listOf("pop", "rap", "urban", "rnb", "afro", "electro").random(rng)
                val firstTitle = (SONG_TITLES_BY_GENRE[genre] ?: SONG_TITLES_BY_GENRE.getValue("pop")).random(rng)
                val initStreams = rng.nextLong(220L, 900L)
                val firstSong = NpcSongRecord(
                    id = "ns_${rookieId}_$day",
                    artistId = rookieId,
                    artistName = rookieName,
                    title = firstTitle,
                    genreId = genre,
                    quality = rng.nextInt(48, 72),
                    releaseDay = day,
                    releaseWeek = week,
                    weeklyStreams = initStreams,
                    totalStreams = initStreams,
                    uniqueListeners = max(120L, initStreams / 2L),
                    recurrentListeners = max(30L, initStreams / 6L),
                    viralScore = rng.nextInt(10, 35)
                )
                val rookieSim = NpcArtistSimState(
                    artistId = rookieId,
                    tier = 3,
                    lifecycleStatus = "emerging",
                    labelId = "independent",
                    labelName = "Indépendant",
                    budgetCash = 1800L,
                    skillsAvg = rng.nextInt(40, 62),
                    ambition = rng.nextInt(55, 92),
                    consistency = rng.nextInt(45, 80),
                    riskAppetite = rng.nextInt(40, 88),
                    popularity = PopularityProfileState(0, 8, 20, 32, 2, 1),
                    fanSegments = FanSegmentsState(180L, 45L, 12L, 2L),
                    songs = listOf(firstSong),
                    lastReleaseDay = day,
                    nextDecisionDay = day + rng.nextInt(3, 8)
                )
                nextNpcs[rookieId] = rookieSim
                val rookieRival = RivalArtistState(
                    id = rookieId,
                    name = rookieName,
                    handle = handle,
                    genreId = genre,
                    personality = listOf("ambitieuse", "spontané", "travailleur", "créatif").random(rng),
                    city = hotCohort?.region ?: listOf("Paris", "Lyon", "Bruxelles", "Marseille", "Montréal").random(rng),
                    fame = 0,
                    popularity = 0,
                    fans = 0L,
                    monthlyListeners = firstSong.weeklyStreams,
                    totalStreams = firstSong.totalStreams,
                    isDebut = true
                )
                cur = cur.copy(rivals = cur.rivals + rookieRival)
                cohortPool = cohortPool.copy(breakoutPromotionsCount = cohortPool.breakoutPromotionsCount + 1)
                headlines.add(0, "S$week · Nouvel espoir $rookieName émerge du circuit indépendant ($genre) avec « $firstTitle ».")
                cur = IndustryBus.emit(
                    cur,
                    "industry.rookie_debut",
                    "GlobalSimulationEngine",
                    "rookie_${rookieId}_$week",
                    "$rookieName débute ($genre)"
                ).first
            }
        }

        cur = cur.copy(
            globalSimulation = cur.globalSimulation.copy(
                npcArtists = nextNpcs,
                labels = labels,
                worldCohortPool = cohortPool,
                headlineLog = headlines.take(30)
            )
        )

        // 3. Autonomous Annual Award Ceremonies (every ~52 weeks or end of year)
        val simYear = 2026 + (day / 365)
        val isYearEndWindow = (week % 52 == 0) || (simYear > cur.globalSimulation.lastAwardYearSimulated && (day % 365) >= 330)
        if (isYearEndWindow && simYear > cur.globalSimulation.lastAwardYearSimulated) {
            cur = runAutonomousAwardSeason(
                state = cur,
                catalogs = catalogs,
                year = simYear,
                isCatchup = isCatchup,
                rng = rng
            )
        }

        // 4. Refresh #1 chart milestone press/news if an NPC or player holds #1 Hot 100
        cur = CareerEcosystemEngine.processWeeklyMerchSales(cur)
        cur = syncSimulationBackToRivals(cur)
        val hot100 = TourAndStageEngine.buildSingleChart(cur, "hot100")
        val top1 = hot100.firstOrNull()
        if (top1 != null && !isCatchup) {
            val dedupe = "chart_no1_w$week"
            val (busState, emitted) = IndustryBus.emit(
                cur,
                "charts.weekly_leader",
                "GlobalSimulationEngine",
                dedupe,
                "#1 Hot 100 S$week : ${top1.title} (${top1.artistName})"
            )
            cur = busState
            if (emitted != null && !top1.isPlayer && rng.nextInt(100) < 65) {
                cur = SocialUniverseEngine.appendAutoPressArticle(
                    state = cur,
                    title = "AllCharts S$week : ${top1.artistName} prend la tête avec « ${top1.title} »",
                    subtitle = "Le classement mondial se resserre au sommet du Hot 100.",
                    body = "Avec un score hebdomadaire de ${Lot1Catalog.formatCompactNumber(top1.score)} points, « ${top1.title} » de ${top1.artistName} s’installe au #1 d’AllCharts cette semaine grâce à une forte dynamique streaming et radio.",
                    category = "Tendances",
                    accentHex = "#F59E0B"
                )
            }
        }

        return cur
    }

    // ------------------------------------------------------------------------
    // DECISION & LIFECYCLE INTERNALS
    // ------------------------------------------------------------------------

    private data class NpcDecisionOutcome(
        val state: AllStarzGameState,
        val npc: NpcArtistSimState,
        val headline: String? = null
    )

    private fun executeNpcDecision(
        state: AllStarzGameState,
        npc: NpcArtistSimState,
        allNpcs: MutableMap<String, NpcArtistSimState>,
        labels: MutableList<SimulatedLabelState>,
        producers: MutableList<SimulatedProducerState>,
        catalogs: LoadedAllStarzCatalogs,
        day: Int,
        week: Int,
        isCatchup: Boolean,
        rng: Random
    ): NpcDecisionOutcome {
        var cur = state
        val rival = cur.rivals.firstOrNull { it.id == npc.artistId }
        val artistName = rival?.name ?: npc.artistId
        val artistHandle = rival?.handle?.ifBlank { "@${artistName.lowercase().replace(" ", "")}" } ?: "@${npc.artistId}"
        val genre = rival?.genreId?.ifBlank { "pop" } ?: "pop"
        val daysSinceRelease = day - npc.lastReleaseDay

        // Possibility of fatigue -> Hiatus for very active Tier 1 artists
        if (npc.songs.size >= 4 && daysSinceRelease in 10..24 && npc.activeTour == null &&
            npc.popularity.currentAttention >= 40 && rng.nextInt(100) < 7
        ) {
            return NpcDecisionOutcome(
                state = cur,
                npc = npc.copy(
                    lifecycleStatus = "hiatus",
                    hiatusUntilDay = day + rng.nextInt(14, 28)
                ),
                headline = "J${day + 1} · $artistName annonce une pause créative pour préparer la suite."
            )
        }

        // Priority 1: Launch Album if 3+ singles exist & not released an album recently
        val lastAlbumDay = npc.albums.maxOfOrNull { it.releaseDay } ?: -99
        if (npc.songs.size >= 3 && (day - lastAlbumDay) >= 36 && rng.nextInt(100) < (24 + npc.ambition / 4)) {
            val albumTitle = ALBUM_TITLES[(npc.albums.size + artistName.length + day) % ALBUM_TITLES.size] +
                if (npc.albums.isNotEmpty()) " Vol. ${npc.albums.size + 1}" else ""
            val trackIds = npc.songs.take(min(8, npc.songs.size)).map { it.id }
            val albId = "nalb_${npc.artistId}_$day"
            val initStreams = max(1500L, npc.fanSegments.totalCommitted() / 2L + npc.popularity.notoriety * 180L)
            val newAlbum = NpcAlbumRecord(
                id = albId,
                artistId = npc.artistId,
                artistName = artistName,
                title = albumTitle,
                genreId = genre,
                releaseDay = day,
                releaseWeek = week,
                songIds = trackIds,
                weeklyStreams = initStreams,
                totalStreams = initStreams,
                salesCount = max(45L, initStreams / 120L),
                eraTheme = "Ère $genre"
            )
            val updatedSongs = npc.songs.map { if (it.id in trackIds) it.copy(albumId = albId) else it }
            val nextNpc = npc.copy(
                lifecycleStatus = "active",
                albums = listOf(newAlbum) + npc.albums.take(5),
                songs = updatedSongs,
                lastReleaseDay = day,
                popularity = npc.popularity.copy(
                    currentAttention = (npc.popularity.currentAttention + 14).coerceAtMost(100),
                    artisticCredibility = (npc.popularity.artisticCredibility + 3).coerceAtMost(100)
                )
            )
            val hl = "J${day + 1} · $artistName sort son album « $albumTitle » ($genre)."
            if (!isCatchup && (npc.tier == 1 || rng.nextInt(100) < 45)) {
                cur = SocialUniverseEngine.appendAutoPressArticle(
                    state = cur,
                    title = "$artistName dévoile l’album « $albumTitle »",
                    subtitle = "${trackIds.size} titres disponibles sur Alltify et en lice pour le Top 200 Albums.",
                    body = "Porté par une identité $genre affirmée${if (npc.labelName != "Indépendant") " sous le label ${npc.labelName}" else " en indépendant"}, $artistName lance officiellement sa nouvelle ère « $albumTitle ».",
                    category = "Musique",
                    accentHex = "#8B5CF6",
                    isBreaking = npc.popularity.notoriety >= 45
                )
                cur = SocialUniverseEngine.appendAutoSocialPost(
                    state = cur,
                    platform = "allgram",
                    authorName = artistName,
                    authorHandle = artistHandle,
                    verified = npc.popularity.notoriety >= 18,
                    text = "Mon nouvel album « $albumTitle » est enfin disponible partout ! Dites-moi votre track préférée.",
                    hashtag = "#NouvelAlbum",
                    fansCount = npc.fanSegments.totalCommitted(),
                    category = "Artistes",
                    mediaLabel = albumTitle
                )
            }
            cur = IndustryBus.emit(cur, "npc.album_released", "GlobalSimulationEngine", "nalb_${npc.artistId}_$day", hl).first
            return NpcDecisionOutcome(cur, nextNpc, hl)
        }

        // Priority 2: Release a new Single (core industry heartbeat)
        if (daysSinceRelease >= (if (npc.tier == 1) 10 else 16) && rng.nextInt(100) < (42 + npc.consistency / 3)) {
            // Assign an available producer
            val prodIdx = producers.indexOfFirst { it.busyUntilDay <= day && it.specialtyGenre == genre }
                .takeIf { it >= 0 } ?: producers.indexOfFirst { it.busyUntilDay <= day }
            val producer = if (prodIdx >= 0) producers[prodIdx] else null
            val prodBonus = if (producer != null) (producer.reputation / 8) else 4
            if (prodIdx >= 0 && producer != null) {
                producers[prodIdx] = producer.copy(
                    busyUntilDay = day + 2,
                    workingWithArtistId = npc.artistId,
                    hitsProduced = producer.hitsProduced + 1,
                    reputation = (producer.reputation + 1).coerceAtMost(99)
                )
            }

            val pool = SONG_TITLES_BY_GENRE[genre] ?: SONG_TITLES_BY_GENRE.getValue("pop")
            val existingTitles = npc.songs.map { it.title }.toSet()
            val title = pool.firstOrNull { it !in existingTitles } ?: "${pool.random(rng)} ${rng.nextInt(2, 9)}"

            // Collab selection (either NPC↔NPC or occasional incoming collab offer to player!)
            var featName = ""
            if (rng.nextInt(100) < 22) {
                val peerEntry = allNpcs.entries.firstOrNull { it.key != npc.artistId && rng.nextInt(100) < 35 }
                featName = peerEntry?.let { e -> cur.rivals.firstOrNull { it.id == e.key }?.name } ?: ""
            } else if (!isCatchup &&
                cur.hasStartedCareer &&
                cur.artist.fame >= max(8, npc.popularity.notoriety - 28) &&
                cur.collabRequests.count { it.direction == "incoming" && it.status == "incoming_pending" } < 3 &&
                rng.nextInt(100) < 6
            ) {
                val alreadyPending = cur.collabRequests.any { it.artistId == npc.artistId && it.status in setOf("incoming_pending", "sent", "countered") }
                if (!alreadyPending) {
                    val offerFee = max(600L, (1000L + npc.popularity.notoriety * 85L))
                    val req = CollabRequestRecord(
                        id = "col_npc_${npc.artistId}_$day",
                        artistId = npc.artistId,
                        artistName = artistName,
                        artistHandle = artistHandle,
                        artistGenre = genre,
                        artistPopularity = npc.popularity.notoriety.coerceIn(10, 99),
                        direction = "incoming",
                        status = "incoming_pending",
                        trackMode = "future",
                        songTitle = title,
                        feeOffer = offerFee,
                        revenueSplit = 45,
                        rightsSplit = 45,
                        versesCount = 1,
                        conditions = "Proposition spontanée pour le single « $title ».",
                        conceptNote = "Session $genre avec $artistName.",
                        lastReason = "$artistName souhaite t'inviter sur « $title ».",
                        dayOffset = day,
                        history = listOf(CollabHistoryItem("artist", "Invitation envoyée ($offerFee € · 45% rev.)"))
                    )
                    cur = cur.copy(collabRequests = listOf(req) + cur.collabRequests)
                }
            }

            // Quality & Organic Reception (hit / standard / flop — completely natural variance!)
            val quality = (npc.skillsAvg + prodBonus + rng.nextInt(-14, 18)).coerceIn(38, 98)
            val roll = rng.nextInt(100)
            val isBreakout = quality >= 78 && roll < (18 + npc.riskAppetite / 5)
            val isFlop = quality < 60 && roll > 65
            val labelBonus = if (npc.labelId != "independent") 1.25 else 1.0
            val featBonus = if (featName.isNotBlank()) 1.22 else 1.0
            val receptionMult = when {
                isBreakout -> 1.85
                isFlop -> 0.42
                else -> 1.0
            }
            val initialStreams = max(
                240L,
                (((quality * 24) + (npc.fanSegments.totalCommitted() * 0.55) + (npc.popularity.currentAttention * 35)) *
                    labelBonus * featBonus * receptionMult * rng.nextDouble(0.85, 1.2))
                    .roundToLong()
            )
            val newSong = NpcSongRecord(
                id = "ns_${npc.artistId}_$day",
                artistId = npc.artistId,
                artistName = artistName,
                title = if (featName.isNotBlank()) "$title (feat. $featName)" else title,
                genreId = genre,
                quality = quality,
                releaseDay = day,
                releaseWeek = week,
                weeklyStreams = initialStreams,
                totalStreams = initialStreams,
                uniqueListeners = max(120L, (initialStreams * 0.56).roundToLong()),
                recurrentListeners = max(30L, (initialStreams * 0.18).roundToLong()),
                accruedWeekStreams = initialStreams,
                viralScore = if (isBreakout) rng.nextInt(68, 94) else if (isFlop) rng.nextInt(8, 28) else rng.nextInt(30, 65),
                featuringArtistName = featName,
                isLeadSingle = true,
                isFlop = isFlop,
                isBreakout = isBreakout
            )

            // Update Actor Memory on NPC, Producer & Owning Label based on reception
            val outcomeTag = if (isBreakout) "hit" else if (isFlop) "flop" else "steady"
            val nextConsecFlops = if (isFlop) npc.memory.consecutiveFlops + 1 else 0
            val nextConsecHits = if (isBreakout) npc.memory.consecutiveHits + 1 else 0
            val nextCaution = (npc.memory.cautionLevel + if (isFlop) 14 else if (isBreakout) -8 else -2).coerceIn(5, 95)
            val nextNpcMemory = npc.memory.copy(
                lastOutcomes = (listOf(outcomeTag) + npc.memory.lastOutcomes).take(10),
                consecutiveFlops = nextConsecFlops,
                consecutiveHits = nextConsecHits,
                cautionLevel = nextCaution,
                lastEventSummary = "${newSong.title} ($outcomeTag)"
            )
            // Adaptive strategy: after 2 consecutive flops, switch producer or build consistency
            val nextPrefProd = if (nextConsecFlops >= 2 && producers.isNotEmpty()) {
                producers.firstOrNull { it.id != npc.preferredProducerId }?.id ?: npc.preferredProducerId
            } else npc.preferredProducerId

            if (prodIdx >= 0 && producer != null) {
                val pNow = producers[prodIdx]
                val pFeeDelta = if (isBreakout) 150L else if (isFlop) -80L else 0L
                val pRepDelta = if (isBreakout) 2 else if (isFlop) -2 else 0
                producers[prodIdx] = pNow.copy(
                    flopsProduced = pNow.flopsProduced + if (isFlop) 1 else 0,
                    reputation = (pNow.reputation + pRepDelta).coerceIn(35, 99),
                    fee = (pNow.fee + pFeeDelta).coerceIn(500L, 18000L),
                    memory = pNow.memory.copy(
                        lastOutcomes = (listOf(outcomeTag) + pNow.memory.lastOutcomes).take(10),
                        consecutiveFlops = if (isFlop) pNow.memory.consecutiveFlops + 1 else 0,
                        consecutiveHits = if (isBreakout) pNow.memory.consecutiveHits + 1 else 0,
                        lastEventSummary = "${newSong.title} ($outcomeTag)"
                    )
                )
            }

            if (npc.labelId != "independent") {
                val lblIdx = labels.indexOfFirst { it.id == npc.labelId }
                if (lblIdx >= 0) {
                    val lbl = labels[lblIdx]
                    val nextLblCaution = (lbl.cautionLevel + if (isFlop) 12 else if (isBreakout) -6 else 0).coerceIn(5, 95)
                    labels[lblIdx] = lbl.copy(
                        cautionLevel = nextLblCaution,
                        minFameRequired = (lbl.minFameRequired + if (nextLblCaution >= 60 && isFlop) 2 else 0).coerceIn(4, 65),
                        memory = lbl.memory.copy(
                            lastOutcomes = (listOf(outcomeTag) + lbl.memory.lastOutcomes).take(10),
                            consecutiveFlops = if (isFlop) lbl.memory.consecutiveFlops + 1 else 0,
                            consecutiveHits = if (isBreakout) lbl.memory.consecutiveHits + 1 else 0,
                            cautionLevel = nextLblCaution,
                            lastEventSummary = "$artistName : ${newSong.title} ($outcomeTag)"
                        )
                    )
                }
            }

            val attDelta = when {
                isBreakout -> 16
                isFlop -> -5
                else -> 7
            }
            val nextNpc = npc.copy(
                lifecycleStatus = "active",
                songs = (listOf(newSong) + npc.songs).take(18),
                lastReleaseDay = day,
                budgetCash = (npc.budgetCash - 650L).coerceAtLeast(300L),
                preferredProducerId = nextPrefProd,
                skillsAvg = (npc.skillsAvg + if (nextConsecFlops >= 2) 2 else 0).coerceAtMost(98),
                memory = nextNpcMemory,
                popularity = npc.popularity.copy(
                    currentAttention = (npc.popularity.currentAttention + attDelta).coerceIn(5, 100),
                    artisticCredibility = (npc.popularity.artisticCredibility + if (quality >= 80) 2 else if (isFlop) -2 else 0).coerceIn(5, 100)
                )
            )
            val hl = when {
                isBreakout -> "J${day + 1} · Carton immédiat pour $artistName avec « ${newSong.title} » !"
                isFlop -> "J${day + 1} · Accueil timide pour « ${newSong.title} » de $artistName."
                else -> "J${day + 1} · $artistName sort son nouveau single « ${newSong.title} »."
            }

            if (!isCatchup && (npc.tier == 1 || isBreakout)) {
                cur = SocialUniverseEngine.appendAutoSocialPost(
                    state = cur,
                    platform = "allx",
                    authorName = artistName,
                    authorHandle = artistHandle,
                    verified = npc.popularity.notoriety >= 18,
                    text = if (featName.isNotBlank()) "Mon nouveau single « ${newSong.title} » avec $featName est enfin dehors !" else "Nouveau single « ${newSong.title} » dispo maintenant sur Alltify !",
                    hashtag = "#NewMusic",
                    fansCount = npc.fanSegments.totalCommitted(),
                    category = "Musique"
                )
                if (isBreakout || rng.nextInt(100) < 40) {
                    cur = SocialUniverseEngine.appendAutoTokVideo(
                        state = cur,
                        authorName = artistName,
                        authorHandle = artistHandle,
                        verified = npc.popularity.notoriety >= 18,
                        caption = "Extrait officiel de « ${newSong.title} » — vous validez le drop ?",
                        soundTitle = "${newSong.title} (Official Audio)",
                        soundUses = max(250, newSong.viralScore * 140),
                        likes = max(300, (npc.fanSegments.totalCommitted() / 8L).toInt().coerceAtMost(85000))
                    )
                }
            }
            cur = IndustryBus.emit(cur, "npc.single_released", "GlobalSimulationEngine", "ns_${npc.artistId}_$day", hl).first
            return NpcDecisionOutcome(cur, nextNpc, hl)
        }

        // Priority 3: Start a Tour if famous enough & not currently touring
        if (npc.activeTour == null && npc.popularity.notoriety >= 20 && npc.songs.isNotEmpty() && rng.nextInt(100) < 16) {
            val scope = when {
                npc.popularity.notoriety >= 65 -> "world"
                npc.popularity.notoriety >= 40 -> "european"
                else -> "national"
            }
            val showCount = when (scope) {
                "world" -> rng.nextInt(10, 18)
                "european" -> rng.nextInt(7, 13)
                else -> rng.nextInt(4, 9)
            }
            val tourTitle = "$artistName ${scope.replaceFirstChar { it.uppercase() }} Tour"
            val newTour = NpcTourRecord(
                id = "ntour_${npc.artistId}_$day",
                artistId = npc.artistId,
                artistName = artistName,
                title = tourTitle,
                scope = scope,
                active = true,
                showsRemaining = showCount
            )
            val hl = "J${day + 1} · $artistName lance « $tourTitle » ($showCount dates)."
            if (!isCatchup && npc.tier == 1) {
                cur = SocialUniverseEngine.appendAutoSocialPost(
                    state = cur,
                    platform = "allx",
                    authorName = artistName,
                    authorHandle = artistHandle,
                    verified = true,
                    text = "Tournée officielle « $tourTitle » ($showCount dates) ! Les billets sont ouverts.",
                    hashtag = "#AllTicket",
                    fansCount = npc.fanSegments.totalCommitted(),
                    category = "Tournées"
                )
            }
            cur = IndustryBus.emit(cur, "npc.tour_started", "GlobalSimulationEngine", "nt_${npc.artistId}_$day", hl).first
            return NpcDecisionOutcome(
                state = cur,
                npc = npc.copy(activeTour = newTour, lifecycleStatus = "touring"),
                headline = hl
            )
        }

        // Priority 4: Promo social push on best recent song
        if (npc.songs.isNotEmpty() && rng.nextInt(100) < 28) {
            val lead = npc.songs.first()
            val boost = rng.nextInt(4, 14)
            val boostedSong = lead.copy(
                viralScore = (lead.viralScore + boost).coerceAtMost(99),
                weeklyStreams = lead.weeklyStreams + max(150L, (npc.fanSegments.totalCommitted() * 0.08).roundToLong())
            )
            val nextSongs = listOf(boostedSong) + npc.songs.drop(1)
            return NpcDecisionOutcome(
                state = cur,
                npc = npc.copy(
                    songs = nextSongs,
                    popularity = npc.popularity.copy(currentAttention = (npc.popularity.currentAttention + 3).coerceAtMost(100))
                )
            )
        }

        return NpcDecisionOutcome(cur, npc)
    }

    private fun applyDailyNpcSongStreams(
        npc: NpcArtistSimState,
        marketGenres: List<MarketGenreState>,
        competitorAggressiveness: Double,
        rng: Random
    ): NpcArtistSimState {
        if (npc.songs.isEmpty()) return npc
        val updatedSongs = npc.songs.map { song ->
            val marketBoost = marketGenres.firstOrNull { song.genreId.contains(it.id, true) || it.id == song.genreId }
                ?.let { 1.0 + (it.trend * 0.04) } ?: 1.0
            val daily = max(
                18L,
                ((song.weeklyStreams / 7.0) * marketBoost * competitorAggressiveness * rng.nextDouble(0.88, 1.15)).roundToLong()
            )
            val nextTotal = song.totalStreams + daily
            val nextUnique = min(nextTotal, song.uniqueListeners + max(1L, (daily * 0.55).roundToLong()))
            val nextRecurrent = min(nextUnique, song.recurrentListeners + max(0L, (daily * 0.22).roundToLong()))
            song.copy(
                weeklyStreams = song.weeklyStreams + daily,
                accruedWeekStreams = song.accruedWeekStreams + daily,
                totalStreams = nextTotal,
                uniqueListeners = nextUnique,
                recurrentListeners = nextRecurrent
            )
        }
        return npc.copy(songs = updatedSongs)
    }

    private fun runAutonomousRadioProgramming(
        state: AllStarzGameState,
        npcs: MutableMap<String, NpcArtistSimState>,
        radios: MutableList<SimulatedRadioState>,
        day: Int,
        isCatchup: Boolean,
        rng: Random
    ): NpcDecisionOutcome {
        var cur = state
        val diff = DifficultyEngine.fromGame(cur)
        val playerReleased = cur.songs.filter { it.released && !it.inVault }
        val allNpcSongs = npcs.values.flatMap { it.songs }

        radios.forEachIndexed { idx, radio ->
            // Every radio updates rotation every 2-3 days
            if ((day + idx) % 2 != 0 && radio.currentRotationSongIds.isNotEmpty()) return@forEachIndexed

            // Candidates: objectively evaluate NPC & player tracks (NO favoritism!)
            data class Candidate(
                val id: String,
                val title: String,
                val artistName: String,
                val genre: String,
                val score: Double,
                val isPlayer: Boolean,
                val ownerNpcId: String?
            )
            val candidates = mutableListOf<Candidate>()
            allNpcSongs.forEach { s ->
                val npc = npcs[s.artistId]
                val genreMatch = if (radio.genre.contains(s.genreId, true) || radio.genre.contains("hit", true) || radio.genre.contains("pop", true)) 12.0 else 0.0
                val artistPop = npc?.popularity?.notoriety ?: 20
                if (s.quality + artistPop >= radio.minPop + 38) {
                    val sc = s.quality * 0.9 + s.viralScore * 0.6 + artistPop * 0.5 + genreMatch
                    candidates += Candidate(s.id, s.title, s.artistName, s.genreId, sc, false, s.artistId)
                }
            }
            playerReleased.forEach { ps ->
                val pitchedHere = cur.radioPitches.any { it.stationId == radio.id && it.songId == ps.id && it.accepted }
                val genreMatch = if (radio.genre.contains(ps.genreId, true) || radio.genre.contains("hit", true)) 12.0 else 0.0
                val pitchBonus = if (pitchedHere) 18.0 else 0.0
                if (ps.quality + cur.artist.fame >= (radio.minPop + 38 + diff.mediaStrictnessOffset) || pitchedHere) {
                    val sc = ps.quality * 0.9 + ps.viralScore * 0.6 + cur.artist.fame * 0.5 + genreMatch + pitchBonus
                    candidates += Candidate(ps.id, ps.title, cur.artist.stageName, ps.genreId, sc, true, null)
                }
            }

            val topRotations = candidates.sortedByDescending { it.score }.take(4)
            if (topRotations.isEmpty()) return@forEachIndexed

            val featured = topRotations.first()
            radios[idx] = radio.copy(
                currentRotationSongIds = topRotations.map { it.id },
                featuredArtistName = featured.artistName,
                featuredSongTitle = featured.title,
                lastRotationDay = day
            )

            // Apply airplay boost to rotated tracks
            val dailyAirplay = max(180L, radio.reach / 2400L)
            topRotations.forEach { rot ->
                if (rot.isPlayer) {
                    val targetSong = cur.songs.firstOrNull { it.id == rot.id }
                    if (targetSong != null) {
                        val gainStreams = dailyAirplay / 5L
                        val (audSong, audState) = AudienceEngine.applyTrackListening(cur, targetSong, gainStreams, "radio")
                        val updatedSong = audSong.copy(
                            radioAirplay = targetSong.radioAirplay + dailyAirplay,
                            totalStreams = targetSong.totalStreams + gainStreams
                        )
                        cur = audState.copy(
                            songs = audState.songs.map { if (it.id == rot.id) updatedSong else it },
                            empire = audState.empire.copy(totalRadioAirplay = audState.empire.totalRadioAirplay + dailyAirplay)
                        )
                    }
                } else if (rot.ownerNpcId != null) {
                    val npc = npcs[rot.ownerNpcId]
                    if (npc != null) {
                        npcs[rot.ownerNpcId] = npc.copy(
                            songs = npc.songs.map { ns ->
                                if (ns.id == rot.id) ns.copy(
                                    radioAirplay = ns.radioAirplay + dailyAirplay,
                                    totalStreams = ns.totalStreams + (dailyAirplay / 5L)
                                ) else ns
                            }
                        )
                    }
                }
            }
        }
        return NpcDecisionOutcome(cur, npcs.values.firstOrNull() ?: NpcArtistSimState())
    }

    private fun runAutonomousLabels(
        state: AllStarzGameState,
        npcs: MutableMap<String, NpcArtistSimState>,
        labels: MutableList<SimulatedLabelState>,
        managers: MutableList<SimulatedManagerState>,
        day: Int,
        week: Int,
        isCatchup: Boolean,
        rng: Random
    ): NpcDecisionOutcome {
        var cur = state
        val diff = DifficultyEngine.fromGame(cur)
        var headline: String? = null

        labels.forEachIndexed { idx, label ->
            val effectiveMinFame = (label.minFameRequired + diff.labelStrictnessOffset + ((label.cautionLevel - 25) / 8)).coerceIn(2, 85)
            // Scout unsigned NPC artists who meet prestige/fame criteria
            if (label.rosterArtistIds.size < 4 && label.treasury >= 25000L && rng.nextInt(100) < 35) {
                val prospect = npcs.values
                    .filter { it.labelId == "independent" && it.popularity.notoriety >= effectiveMinFame }
                    .maxByOrNull { it.fanSegments.totalCommitted() + it.popularity.currentAttention * 200L }
                if (prospect != null) {
                    val mgr = managers.firstOrNull { prospect.artistId in it.rosterArtistIds }
                    val mgrNegBonus = if (mgr != null) 1.0 + (mgr.negotiationSkill / 250.0) else 1.0
                    val cautionDiscount = (1.0 - (label.cautionLevel / 260.0)).coerceIn(0.65, 1.05)
                    val advance = max(5000L, (label.treasury * 0.08 * mgrNegBonus * cautionDiscount).roundToLong().coerceAtMost(75000L))
                    labels[idx] = label.copy(
                        rosterArtistIds = label.rosterArtistIds + prospect.artistId,
                        treasury = (label.treasury - advance).coerceAtLeast(10000L)
                    )
                    npcs[prospect.artistId] = prospect.copy(
                        labelId = label.id,
                        labelName = label.name,
                        budgetCash = prospect.budgetCash + advance,
                        popularity = prospect.popularity.copy(influence = (prospect.popularity.influence + 5).coerceAtMost(100))
                    )
                    val pName = cur.rivals.firstOrNull { it.id == prospect.artistId }?.name ?: prospect.artistId
                    headline = "J${day + 1} · ${label.name} signe $pName (avance ${Lot1Catalog.formatCurrencyEuro(advance)})."
                    if (!isCatchup) {
                        cur = SocialUniverseEngine.appendAutoPressArticle(
                            state = cur,
                            title = "Signature officielle : $pName rejoint ${label.name}",
                            subtitle = "Un contrat stratégique qui rebat les cartes du marché.",
                            body = "En pleine ascension, $pName vient de parapher un accord avec ${label.name}, bénéficiant désormais d’un soutien marketing et radio renforcé pour ses prochaines sorties.",
                            category = "Business",
                            accentHex = "#10B981"
                        )
                    }
                }
            }

            // Objectively evaluate player for a label distribution/signing deal offer (never forced)
            if (cur.hasStartedCareer &&
                cur.artist.fame >= effectiveMinFame &&
                cur.empire.dealOffers.none { it.partner == label.name && it.status == "pending" } &&
                cur.empire.dealOffers.size < 10 &&
                rng.nextInt(100) < 12
            ) {
                val cautionMult = (1.0 - (label.cautionLevel / 280.0)).coerceIn(0.65, 1.05)
                val offerAmt = max(8000L, ((10000L + cur.artist.fame * 280L + cur.artist.fans / 20L) * cautionMult).roundToLong().coerceAtMost(250000L))
                val deal = DealOfferRecord(
                    id = "deal_lbl_${label.id}_$day",
                    kind = "distribution",
                    partner = label.name,
                    title = "Contrat ${label.tier.uppercase()} · ${label.name}",
                    amount = offerAmt,
                    durationWeeks = 12,
                    obligations = "Partage ${label.royaltySharePct}% streaming · 1 projet",
                    royaltySharePct = label.royaltySharePct,
                    week = week,
                    endWeek = week + 12
                )
                cur = cur.copy(
                    empire = cur.empire.copy(dealOffers = (listOf(deal) + cur.empire.dealOffers).take(12))
                )
            }
        }
        return NpcDecisionOutcome(cur, npcs.values.firstOrNull() ?: NpcArtistSimState(), headline)
    }

    private fun runAutonomousManagers(
        npcs: MutableMap<String, NpcArtistSimState>,
        managers: MutableList<SimulatedManagerState>,
        day: Int,
        rng: Random
    ): String? {
        var headline: String? = null
        managers.forEachIndexed { idx, mgr ->
            if (mgr.rosterArtistIds.size < 4 && rng.nextInt(100) < 28) {
                val client = npcs.values
                    .filter { it.managerId.isBlank() && it.popularity.notoriety >= mgr.minFameRequired }
                    .maxByOrNull { it.ambition + it.popularity.currentAttention }
                if (client != null) {
                    managers[idx] = mgr.copy(
                        rosterArtistIds = mgr.rosterArtistIds + client.artistId,
                        reputation = (mgr.reputation + 1).coerceAtMost(99),
                        memory = mgr.memory.copy(lastEventSummary = "Signature client ${client.artistId}")
                    )
                    npcs[client.artistId] = client.copy(
                        managerId = mgr.id,
                        popularity = client.popularity.copy(influence = (client.popularity.influence + 2).coerceAtMost(100))
                    )
                    headline = "J${day + 1} · Le manager ${mgr.name} prend en main la stratégie de ${client.songs.firstOrNull()?.artistName ?: client.artistId}."
                }
            }
        }
        return headline
    }

    private fun runAutonomousMediaOutlets(
        state: AllStarzGameState,
        npcs: MutableMap<String, NpcArtistSimState>,
        outlets: MutableList<SimulatedMediaOutletState>,
        day: Int,
        isCatchup: Boolean,
        rng: Random
    ): NpcDecisionOutcome {
        var cur = state
        var headline: String? = null
        if (outlets.isEmpty()) return NpcDecisionOutcome(cur, NpcArtistSimState())
        val diff = DifficultyEngine.fromGame(cur)
        val outletIdx = day % outlets.size
        val outlet = outlets[outletIdx]

        // Review either top recent player release or a trending NPC release
        val recentPlayerSong = cur.songs.firstOrNull { it.released && (day - it.releaseDay) in 0..7 }
        if (recentPlayerSong != null && rng.nextInt(100) < 35) {
            val baseTrust = outlet.artistTrust[cur.playerId] ?: 50
            val threshold = 66 + diff.mediaStrictnessOffset
            val positive = (recentPlayerSong.quality + (baseTrust - 50) / 3) >= threshold
            val nextTrust = (baseTrust + if (positive) 4 else -4).coerceIn(10, 98)
            val updatedTrustMap = outlet.artistTrust + (cur.playerId to nextTrust)
            outlets[outletIdx] = outlet.copy(
                artistTrust = updatedTrustMap,
                articlesPublished = outlet.articlesPublished + 1,
                memory = outlet.memory.copy(
                    lastOutcomes = (listOf(if (positive) "praise" else "critique") + outlet.memory.lastOutcomes).take(10),
                    lastEventSummary = "${outlet.name}: ${recentPlayerSong.title}"
                )
            )
            cur = cur.copy(
                artist = cur.artist.copy(
                    hype = (cur.artist.hype + if (positive) 3 else -1).coerceIn(0, 100),
                    reputation = (cur.artist.reputation + if (positive) 2 else -1).coerceIn(0, 100)
                )
            )
            if (!isCatchup) {
                cur = SocialUniverseEngine.appendAutoPressArticle(
                    state = cur,
                    title = if (positive) "${outlet.name} salue « ${recentPlayerSong.title} » de ${cur.artist.stageName}" else "${outlet.name} reste exigeant face à « ${recentPlayerSong.title} »",
                    subtitle = "Chronique éditoriale (${outlet.editorialBias}) · Crédibilité ${outlet.credibility}/100",
                    body = if (positive) {
                        "La rédaction de ${outlet.name} souligne la qualité (${recentPlayerSong.quality}/100) et l’identité sonore de « ${recentPlayerSong.title} », propulsant la visibilité de ${cur.artist.stageName}."
                    } else {
                        "${outlet.name} relève une prise de risque encore timide sur « ${recentPlayerSong.title} » et attend une réponse artistique plus marquée."
                    },
                    category = "Musique",
                    accentHex = if (positive) "#10B981" else "#F59E0B"
                )
            }
            headline = "J${day + 1} · ${outlet.name} publie une chronique sur « ${recentPlayerSong.title} »."
        } else {
            val spotlightNpc = npcs.values.filter { it.songs.isNotEmpty() }.maxByOrNull { it.songs.first().viralScore }
            val topSong = spotlightNpc?.songs?.firstOrNull()
            if (spotlightNpc != null && topSong != null && rng.nextInt(100) < 40) {
                val baseTrust = outlet.artistTrust[spotlightNpc.artistId] ?: 50
                val positive = topSong.quality >= (62 + diff.mediaStrictnessOffset)
                val updatedTrust = outlet.artistTrust + (spotlightNpc.artistId to (baseTrust + if (positive) 3 else -2).coerceIn(10, 98))
                outlets[outletIdx] = outlet.copy(
                    artistTrust = updatedTrust,
                    articlesPublished = outlet.articlesPublished + 1
                )
                npcs[spotlightNpc.artistId] = spotlightNpc.copy(
                    popularity = spotlightNpc.popularity.copy(
                        currentAttention = (spotlightNpc.popularity.currentAttention + if (positive) 3 else -1).coerceIn(5, 100)
                    )
                )
                headline = "J${day + 1} · ${outlet.name} met en avant « ${topSong.title} » (${topSong.artistName})."
            }
        }
        return NpcDecisionOutcome(cur, npcs.values.firstOrNull() ?: NpcArtistSimState(), headline)
    }

    private fun tickWorldCohortPool(
        pool: WorldCohortPoolState,
        day: Int,
        competitorAggressiveness: Double,
        rng: Random
    ): WorldCohortPoolState {
        if (pool.cohorts.isEmpty()) return buildInitialWorldCohortPool(day)
        val updatedCohorts = pool.cohorts.map { c ->
            val shift = rng.nextInt(-2, 4)
            val nextMomentum = (c.momentum + shift).coerceIn(-8, 12)
            val nextSat = (c.saturationIndex + rng.nextDouble(-0.02, 0.025) * competitorAggressiveness).coerceIn(0.25, 0.92)
            val nextStreams = max(500_000L, (c.weeklyCohortStreams * (1.0 + nextMomentum * 0.015) * competitorAggressiveness).roundToLong())
            c.copy(
                momentum = nextMomentum,
                saturationIndex = nextSat,
                weeklyCohortStreams = nextStreams
            )
        }
        val avgSat = updatedCohorts.map { it.saturationIndex }.average().coerceIn(0.4, 1.8)
        return pool.copy(
            cohorts = updatedCohorts,
            totalSimulatedPoolArtists = updatedCohorts.sumOf { it.artistCount },
            globalCompetitionIndex = avgSat * competitorAggressiveness,
            lastUpdatedDay = day
        )
    }

    private fun runAutonomousBrands(
        state: AllStarzGameState,
        npcs: MutableMap<String, NpcArtistSimState>,
        brands: MutableList<SimulatedBrandState>,
        day: Int,
        rng: Random
    ): AllStarzGameState {
        brands.forEachIndexed { idx, brand ->
            if (brand.activeArtistIds.size < 3 && rng.nextInt(100) < 30) {
                val candidate = npcs.values
                    .filter { it.activeSponsorBrandId.isBlank() && it.popularity.notoriety >= brand.minFame && it.popularity.artisticCredibility >= 30 }
                    .maxByOrNull { it.popularity.compositeScore() }
                if (candidate != null) {
                    val fee = (brand.budgetPool * 0.25).roundToLong()
                    brands[idx] = brand.copy(activeArtistIds = brand.activeArtistIds + candidate.artistId)
                    npcs[candidate.artistId] = candidate.copy(
                        activeSponsorBrandId = brand.id,
                        budgetCash = candidate.budgetCash + fee,
                        popularity = candidate.popularity.copy(influence = (candidate.popularity.influence + 3).coerceAtMost(100))
                    )
                }
            }
        }
        return state
    }

    private fun runAutonomousAwardSeason(
        state: AllStarzGameState,
        catalogs: LoadedAllStarzCatalogs,
        year: Int,
        isCatchup: Boolean,
        rng: Random
    ): AllStarzGameState {
        var cur = state
        val npcs = cur.globalSimulation.npcArtists
        val ceremonies = catalogs.appsCatalog.awardCeremonies
        if (ceremonies.isEmpty()) return cur

        data class Contender(
            val id: String,
            val name: String,
            val isPlayer: Boolean,
            val overall: Long,
            val streams: Long,
            val albumScore: Long,
            val viral: Long,
            val live: Long
        )

        val contenders = mutableListOf<Contender>()
        if (cur.hasStartedCareer) {
            contenders += Contender(
                id = cur.playerId,
                name = cur.artist.stageName,
                isPlayer = true,
                overall = cur.artist.totalStreams / 100L + cur.artist.fame * 800L + cur.globalSimulation.playerPopularity.artisticCredibility * 300L,
                streams = cur.artist.totalStreams,
                albumScore = cur.projects.sumOf { it.totalStreams + it.salesCount * 90L },
                viral = (cur.songs.maxOfOrNull { it.viralScore } ?: 0) * 1000L + cur.viralChallengesCount * 1500L,
                live = cur.tours.sumOf { it.totalTicketsSold.toLong() * 50L }
            )
        }
        npcs.values.forEach { npc ->
            val rName = cur.rivals.firstOrNull { it.id == npc.artistId }?.name ?: npc.artistId
            val npcStreams = npc.songs.sumOf { it.totalStreams }
            contenders += Contender(
                id = npc.artistId,
                name = rName,
                isPlayer = false,
                overall = npcStreams / 100L + npc.popularity.notoriety * 800L + npc.popularity.artisticCredibility * 300L,
                streams = npcStreams,
                albumScore = npc.albums.sumOf { it.totalStreams + it.salesCount * 90L },
                viral = (npc.songs.maxOfOrNull { it.viralScore } ?: 0) * 1000L,
                live = (npc.activeTour?.ticketsSoldTotal ?: 0L) * 50L
            )
        }
        if (contenders.isEmpty()) return cur

        val seasonWinners = mutableListOf<AwardSeasonWinnerRecord>()
        val updatedNpcs = npcs.toMutableMap()
        val archiveAdds = mutableListOf<ArchiveEntry>()
        var playerWinsThisYear = 0

        ceremonies.forEach { cer ->
            cer.categories.take(2).forEach { cat ->
                val ranked = contenders.sortedByDescending { c ->
                    val base = when {
                        cat.metric.contains("album", true) -> c.albumScore
                        cat.metric.contains("stream", true) -> c.streams
                        cat.metric.contains("viral", true) || cat.metric.contains("tok", true) -> c.viral
                        cat.metric.contains("tour", true) || cat.metric.contains("live", true) -> c.live
                        else -> c.overall
                    }
                    base + rng.nextLong(0L, 4500L)
                }
                val top3 = ranked.take(3)
                val winner = top3.first()
                seasonWinners += AwardSeasonWinnerRecord(
                    ceremonyId = cer.id,
                    ceremonyName = cer.name,
                    categoryName = cat.name,
                    year = year,
                    winnerArtistId = winner.id,
                    winnerArtistName = winner.name,
                    isPlayer = winner.isPlayer,
                    nominees = top3.map { it.name }
                )

                if (winner.isPlayer) {
                    playerWinsThisYear += 1
                    cur = EmpireEngine.addFinanceEntry(cur, "Prix ${cer.shortName} ($year)", "event", 5000L)
                    cur = cur.copy(
                        awardWins = (listOf(
                            AwardWinRecord("awd_auto_${cer.id}_${cat.id}_$year", cer.id, cer.name, cat.name, year, true)
                        ) + cur.awardWins).take(40),
                        empire = cur.empire.copy(awardsWinsCount = cur.empire.awardsWinsCount + 1),
                        artist = cur.artist.copy(
                            fame = (cur.artist.fame + 5).coerceIn(0, 100),
                            hype = (cur.artist.hype + 8).coerceIn(0, 100)
                        )
                    )
                } else {
                    val wNpc = updatedNpcs[winner.id]
                    if (wNpc != null) {
                        updatedNpcs[winner.id] = wNpc.copy(
                            awardsWonCount = wNpc.awardsWonCount + 1,
                            popularity = wNpc.popularity.copy(
                                notoriety = (wNpc.popularity.notoriety + 4).coerceAtMost(100),
                                influence = (wNpc.popularity.influence + 5).coerceAtMost(100)
                            )
                        )
                    }
                }
            }

            val mainWinner = seasonWinners.lastOrNull { it.ceremonyId == cer.id }
            if (mainWinner != null) {
                archiveAdds += ArchiveEntry(
                    id = "arch_awd_${cer.id}_$year",
                    year = year,
                    kind = "award",
                    title = "${cer.shortName} · ${mainWinner.categoryName}",
                    artist = mainWinner.winnerArtistName,
                    impact = "Sacré devant ${mainWinner.nominees.filter { it != mainWinner.winnerArtistName }.joinToString(", ")}",
                    isPlayer = mainWinner.isPlayer
                )
            }
        }

        if (!isCatchup && seasonWinners.isNotEmpty()) {
            val summaryLines = seasonWinners.take(4).joinToString(" · ") { "${it.ceremonyName}: ${it.winnerArtistName} (${it.categoryName})" }
            cur = SocialUniverseEngine.appendAutoPressArticle(
                state = cur,
                title = "Palmarès officiel AllAwards $year : les grands gagnants dévoilés",
                subtitle = if (playerWinsThisYear > 0) "${cur.artist.stageName} repart avec $playerWinsThisYear trophée(s) !" else "La scène mondiale salue les lauréats de la saison $year.",
                body = "Les académies ont tranché sur la base des performances streaming, scéniques et artistiques de l’année $year : $summaryLines.",
                category = "Récompenses",
                accentHex = "#EAB308",
                isBreaking = true
            )
            cur = IndustryBus.emit(cur, "awards.season_completed", "GlobalSimulationEngine", "awd_season_$year", "Gala AllAwards $year clôturé").first
        }

        return cur.copy(
            empire = cur.empire.copy(
                archive = (archiveAdds + cur.empire.archive).take(40)
            ),
            globalSimulation = cur.globalSimulation.copy(
                npcArtists = updatedNpcs,
                awardWinners = (seasonWinners + cur.globalSimulation.awardWinners).take(48),
                lastAwardYearSimulated = year
            )
        )
    }

    // ------------------------------------------------------------------------
    // UNIFIED POPULARITY & FAN SEGMENTATION (ZERO FAVORITISM)
    // ------------------------------------------------------------------------

    fun computePlayerPopularity(
        state: AllStarzGameState,
        prev: PopularityProfileState
    ): PopularityProfileState {
        val a = state.artist
        val dramaBoost = if (state.dramaEngine.activeMajor != null) 12 else 0
        val avgQuality = state.songs.filter { it.released }.takeLast(5).map { it.quality }.average().takeIf { !it.isNaN() } ?: 48.0
        val activeTerritories = state.empire.territories.values.count { it.unlocked && it.presence >= 25 }

        val notoriety = ((a.fame * 0.75) + min(25.0, a.totalStreams / 150000.0)).roundToInt().coerceIn(0, 100)
        val attention = ((a.hype * 0.78) + dramaBoost + (state.songs.count { it.released && (a.weeksActive - it.releaseWeek) <= 2 } * 8))
            .roundToInt().coerceIn(0, 100)
        val loyalty = ((prev.fanLoyalty * 0.7) + (state.empire.reputation6.artistique * 0.2) + (min(10, a.concertsPlayed) * 1.5))
            .roundToInt().coerceIn(10, 100)
        val credibility = ((avgQuality * 0.55) + (state.empire.reputation6.artistique * 0.45)).roundToInt().coerceIn(10, 100)
        val influence = ((state.empire.influenceScore * 0.5) + (notoriety * 0.35) + (state.empire.awardsWinsCount * 6))
            .roundToInt().coerceIn(0, 100)
        val intl = ((activeTerritories * 12) + (state.empire.reputation6.internationale * 0.45)).roundToInt().coerceIn(5, 100)

        return PopularityProfileState(notoriety, attention, loyalty, credibility, influence, intl)
    }

    fun computePlayerFanSegments(
        state: AllStarzGameState,
        pop: PopularityProfileState
    ): FanSegmentsState {
        val baseFans = state.artist.fans.coerceAtLeast(0L)
        val loyalRatio = (pop.fanLoyalty / 100.0).coerceIn(0.12, 0.55)
        val superRatio = ((pop.fanLoyalty * pop.artisticCredibility) / 28000.0).coerceIn(0.02, 0.16)
        val superfans = (baseFans * superRatio).roundToLong()
        val loyal = (baseFans * loyalRatio * 0.55).roundToLong()
        val regular = max(0L, baseFans - superfans - loyal)
        val casual = max(state.artist.monthlyListeners, (baseFans * (1.2 + pop.currentAttention / 80.0)).roundToLong())
        return FanSegmentsState(casual, regular, loyal, superfans)
    }

    private fun refreshNpcPopularityAndFans(npc: NpcArtistSimState, day: Int): NpcArtistSimState {
        val totalStreams = npc.songs.sumOf { it.totalStreams }
        val weeklyStreams = npc.songs.sumOf { it.weeklyStreams }
        val bestQuality = npc.songs.take(4).map { it.quality }.average().takeIf { !it.isNaN() } ?: 60.0
        val freshDays = max(0, day - npc.lastReleaseDay)
        val activityCooling = if (freshDays > 35 && npc.activeTour == null) -1 else 0

        val segTotal = npc.fanSegments.totalCommitted()
        val nextNotoriety = max(
            npc.popularity.notoriety,
            ((segTotal / 2400.0) + min(30.0, totalStreams / 220000.0)).roundToInt()
        ).coerceIn(0, 100)
        val nextAttention = (npc.popularity.currentAttention + activityCooling).coerceIn(6, 100)
        val nextCred = ((bestQuality * 0.6) + (npc.consistency * 0.4)).roundToInt().coerceIn(20, 99)
        val nextInfluence = ((nextNotoriety * 0.55) + (npc.awardsWonCount * 8) + if (npc.labelId != "independent") 8 else 0)
            .roundToInt().coerceIn(2, 100)
        val nextLoyalty = (npc.popularity.fanLoyalty + if (bestQuality >= 76) 1 else 0).coerceIn(25, 98)

        val nextCasual = max(weeklyStreams / 2L, (segTotal * (1.35 + nextAttention / 95.0)).roundToLong())
        return npc.copy(
            popularity = npc.popularity.copy(
                notoriety = nextNotoriety,
                currentAttention = nextAttention,
                fanLoyalty = nextLoyalty,
                artisticCredibility = nextCred,
                influence = nextInfluence
            ),
            fanSegments = npc.fanSegments.copy(casualListeners = nextCasual)
        )
    }

    private fun computeAutonomousMarketGenres(
        current: List<MarketGenreState>,
        npcs: Collection<NpcArtistSimState>,
        cohortPool: WorldCohortPoolState,
        state: AllStarzGameState,
        week: Int
    ): List<MarketGenreState> {
        val genreHeat = mutableMapOf<String, Long>()
        npcs.forEach { npc ->
            npc.songs.forEach { s ->
                val key = when {
                    s.genreId.contains("hip", true) || s.genreId.contains("trap", true) || s.genreId.contains("urban", true) -> "rap"
                    s.genreId.contains("afro", true) -> "afro"
                    s.genreId.contains("rnb", true) -> "rnb"
                    s.genreId.contains("electro", true) -> "electro"
                    s.genreId.contains("indie", true) -> "indie"
                    s.genreId.contains("rock", true) -> "rock"
                    else -> "pop"
                }
                genreHeat[key] = (genreHeat[key] ?: 0L) + s.weeklyStreams
            }
        }
        cohortPool.cohorts.forEach { c ->
            val key = if (c.genreId in listOf("urban", "trap", "hiphop")) "rap" else c.genreId
            genreHeat[key] = (genreHeat[key] ?: 0L) + (c.weeklyCohortStreams / 10L)
        }
        state.songs.filter { it.released }.forEach { s ->
            val key = if (s.genreId in listOf("urban", "trap", "hiphop")) "rap" else s.genreId
            genreHeat[key] = (genreHeat[key] ?: 0L) + s.weeklyStreams
        }
        val maxHeat = (genreHeat.values.maxOrNull() ?: 1L).coerceAtLeast(1L)

        return current.mapIndexed { idx, g ->
            val wave = ((week + idx * 3) % 5) - 2
            val heatScore = ((genreHeat[g.id] ?: 0L) * 4.0 / maxHeat).roundToInt()
            val cohortMomentum = cohortPool.cohorts.firstOrNull { it.genreId == g.id }?.momentum ?: 0
            val push = if (state.empire.trendPushGenre == g.id) 1 else 0
            val trend = (wave + heatScore + (cohortMomentum / 4) - 1 + push).coerceIn(-4, 6)
            val status = when {
                trend >= 3 -> "Émergent"
                trend >= 1 -> "En hausse"
                trend <= -2 -> "En déclin"
                else -> "Stable"
            }
            val nextShare = (g.share + if (trend >= 3) 1 else if (trend <= -3) -1 else 0).coerceIn(3, 38)
            g.copy(trend = trend, status = status, share = nextShare)
        }
    }

    private fun syncSimulationBackToRivals(state: AllStarzGameState): AllStarzGameState {
        val npcs = state.globalSimulation.npcArtists
        if (npcs.isEmpty()) return state

        val updatedRivals = state.rivals.map { r ->
            if (r.id.startsWith("plr_")) return@map r
            val sim = npcs[r.id] ?: return@map r
            val totalStreams = max(r.totalStreams, sim.songs.sumOf { it.totalStreams })
            val weeklyStreams = sim.songs.sumOf { it.weeklyStreams }
            val committedFans = max(r.fans, sim.fanSegments.totalCommitted())
            val monthlyListeners = max(r.monthlyListeners, max(sim.fanSegments.casualListeners, (weeklyStreams * 1.45).roundToLong()))
            val fameVal = sim.popularity.notoriety.coerceIn(0, 100)
            val popVal = sim.popularity.compositeScore().coerceIn(0, 100)
            r.copy(
                fame = if (r.isDebut && totalStreams < 5000L) 0 else fameVal,
                popularity = if (r.isDebut && totalStreams < 5000L) 0 else popVal,
                fans = committedFans,
                monthlyListeners = monthlyListeners,
                totalStreams = totalStreams,
                isDebut = r.isDebut && fameVal == 0
            )
        }
        return state.copy(rivals = updatedRivals)
    }

    // ------------------------------------------------------------------------
    // INITIAL SEED BUILDERS
    // ------------------------------------------------------------------------

    private fun buildInitialNpcState(
        rival: RivalArtistState,
        rankIdx: Int,
        dayOffset: Int,
        week: Int
    ): NpcArtistSimState {
        val tier = when {
            rankIdx < 10 -> 1
            rankIdx < 16 -> 2
            else -> 3
        }
        val genre = rival.genreId.ifBlank { "pop" }
        val pool = SONG_TITLES_BY_GENRE[genre] ?: SONG_TITLES_BY_GENRE.getValue("pop")
        val seedRng = Random(rival.id.hashCode().toLong() + 97L)
        val songCount = if (rival.totalStreams > 0L) (if (tier == 1) 2 else 1) else 1

        val baseFans = rival.fans.coerceAtLeast(if (rival.isDebut) 0L else 1200L)
        val songs = (0 until songCount).map { sIdx ->
            val title = pool[(rankIdx + sIdx * 3) % pool.size]
            val shareStreams = max(400L, rival.totalStreams / max(1, songCount))
            val wStreams = max(350L, (rival.monthlyListeners / (3L + sIdx)).coerceAtLeast(450L))
            NpcSongRecord(
                id = "ns_init_${rival.id}_$sIdx",
                artistId = rival.id,
                artistName = rival.name,
                title = title,
                genreId = genre,
                quality = (56 + (rival.fame / 3) + sIdx * 3).coerceIn(48, 94),
                releaseDay = max(0, dayOffset - (sIdx * 10)),
                releaseWeek = max(1, week - sIdx),
                weeklyStreams = wStreams,
                totalStreams = shareStreams,
                radioAirplay = if (rival.fame >= 25) wStreams / 3L else 0L,
                digitalSales = max(5L, shareStreams / 140L),
                viralScore = (32 + rival.popularity / 2).coerceIn(15, 92),
                lifecyclePhase = if (sIdx == 0) "croissance" else "stabilisation",
                certification = EmpireEngine.getCertificationLevel(shareStreams),
                isLeadSingle = sIdx == 0
            )
        }

        val albums = if (tier == 1 && rival.fame >= 30) {
            val albTitle = ALBUM_TITLES[rankIdx % ALBUM_TITLES.size]
            listOf(
                NpcAlbumRecord(
                    id = "nalb_init_${rival.id}",
                    artistId = rival.id,
                    artistName = rival.name,
                    title = albTitle,
                    genreId = genre,
                    releaseDay = max(0, dayOffset - 14),
                    releaseWeek = max(1, week - 2),
                    songIds = songs.map { it.id },
                    weeklyStreams = songs.sumOf { it.weeklyStreams },
                    totalStreams = max(8000L, rival.totalStreams / 2L),
                    salesCount = max(120L, rival.totalStreams / 450L),
                    eraTheme = "Ère $genre"
                )
            )
        } else emptyList()

        val pop = PopularityProfileState(
            notoriety = rival.fame.coerceIn(0, 100),
            currentAttention = rival.popularity.coerceIn(5, 100),
            fanLoyalty = (42 + rival.fame / 4).coerceIn(30, 88),
            artisticCredibility = (52 + rival.fame / 5).coerceIn(35, 92),
            influence = (rival.fame * 0.7).roundToInt().coerceIn(5, 95),
            internationalReach = (15 + rival.fame * 0.65).roundToInt().coerceIn(5, 95)
        )
        val segs = FanSegmentsState(
            casualListeners = max(rival.monthlyListeners, (baseFans * 1.4).roundToLong()),
            regularFans = (baseFans * 0.62).roundToLong(),
            loyalFans = (baseFans * 0.30).roundToLong(),
            superfans = (baseFans * 0.08).roundToLong()
        )

        return NpcArtistSimState(
            artistId = rival.id,
            tier = tier,
            lifecycleStatus = if (rival.isDebut) "emerging" else "active",
            budgetCash = max(3500L, (rival.fame * 1200L) + 4000L),
            skillsAvg = (52 + rival.fame / 3).coerceIn(45, 92),
            ambition = seedRng.nextInt(55, 92),
            consistency = seedRng.nextInt(50, 88),
            riskAppetite = seedRng.nextInt(38, 86),
            popularity = pop,
            fanSegments = segs,
            songs = songs,
            albums = albums,
            lastReleaseDay = dayOffset - seedRng.nextInt(2, 12),
            nextDecisionDay = dayOffset + seedRng.nextInt(1, 5),
            careerGoal = listOf("chart_top", "album_era", "world_tour", "viral_breakout").random(seedRng)
        )
    }

    private fun buildInitialLabels(
        catalogs: LoadedAllStarzCatalogs,
        npcs: Map<String, NpcArtistSimState>
    ): List<SimulatedLabelState> {
        val offers = catalogs.appsCatalog.labelOffers
        val topNpcIds = npcs.values.sortedByDescending { it.popularity.notoriety }.map { it.artistId }
        val base = if (offers.isNotEmpty()) {
            offers.mapIndexed { idx, lo ->
                val assigned = topNpcIds.drop(idx * 2).take(2)
                val tierLabel = when {
                    lo.advance >= 50000L -> "major"
                    lo.advance >= 20000L -> "mid"
                    else -> "indie"
                }
                SimulatedLabelState(
                    id = lo.id,
                    name = lo.name,
                    focusGenre = if (idx % 2 == 0) "pop" else "rap",
                    tier = tierLabel,
                    treasury = max(80000L, lo.advance * 12L),
                    prestige = 55 + idx * 10,
                    rosterArtistIds = assigned,
                    strategy = if (tierLabel == "major") "global_major" else "talent_scout",
                    royaltySharePct = lo.royaltyPct.coerceIn(12, 35),
                    marketingBudgetWeekly = max(4000L, lo.advance / 4L),
                    minFameRequired = max(lo.minFame, (idx * 10).coerceAtLeast(5))
                )
            }
        } else {
            listOf(
                SimulatedLabelState("lbl_horizon", "Horizon Records", "pop", "major", 650000L, 84, topNpcIds.take(2), "global_major", 24, 15000L, minFameRequired = 25),
                SimulatedLabelState("lbl_eclipse", "Éclipse Music", "rap", "mid", 260000L, 68, topNpcIds.drop(2).take(2), "hit_factory", 20, 8000L, minFameRequired = 12)
            )
        }
        return base
    }

    private fun buildInitialProducers(catalogs: LoadedAllStarzCatalogs): List<SimulatedProducerState> {
        val fromStudio = StudioData.PRODUCERS.map { p ->
            SimulatedProducerState(
                id = p.id,
                name = p.name,
                specialtyGenre = p.specialties.firstOrNull() ?: "pop",
                reputation = p.reputation.coerceIn(50, 98),
                fee = p.baseFee
            )
        }
        val fromPros = catalogs.appsCatalog.pros.take(4).map { pro ->
            SimulatedProducerState(
                id = pro.id,
                name = pro.name,
                specialtyGenre = "pop",
                reputation = 72,
                fee = 1800L
            )
        }
        return (fromStudio + fromPros).distinctBy { it.id }
    }

    private fun buildInitialRadios(
        catalogs: LoadedAllStarzCatalogs,
        npcs: List<NpcArtistSimState>
    ): List<SimulatedRadioState> {
        return catalogs.appsCatalog.radioStations.mapIndexed { idx, st ->
            val featNpc = npcs.getOrNull(idx % max(1, npcs.size))
            val featSong = featNpc?.songs?.firstOrNull()
            SimulatedRadioState(
                id = st.id,
                name = st.name,
                genre = st.genre,
                minPop = st.minPop,
                reach = st.reach,
                currentRotationSongIds = listOfNotNull(featSong?.id),
                featuredArtistName = featSong?.artistName ?: "",
                featuredSongTitle = featSong?.title ?: ""
            )
        }
    }

    private fun buildInitialBrands(catalogs: LoadedAllStarzCatalogs): List<SimulatedBrandState> {
        return catalogs.appsCatalog.brands.map { b ->
            SimulatedBrandState(
                id = b.id,
                name = b.name,
                sector = b.sector,
                budgetPool = b.budget,
                minFame = b.minFame
            )
        }
    }

    private fun buildInitialManagers(npcs: Map<String, NpcArtistSimState>): List<SimulatedManagerState> {
        val topIds = npcs.values.sortedByDescending { it.popularity.notoriety }.map { it.artistId }
        return listOf(
            SimulatedManagerState("mgr_claire_d", "Claire Delacroix", "negociation", 78, 15, 18, 76, topIds.take(1)),
            SimulatedManagerState("mgr_marc_v", "Marc Valmont", "international", 84, 18, 30, 82, topIds.drop(1).take(1)),
            SimulatedManagerState("mgr_ines_k", "Inès Khelifi", "festival", 66, 14, 10, 64, emptyList()),
            SimulatedManagerState("mgr_lucas_b", "Lucas Bernard", "image", 62, 12, 5, 58, emptyList())
        )
    }

    private fun buildInitialMediaOutlets(): List<SimulatedMediaOutletState> = listOf(
        SimulatedMediaOutletState("med_allpress", "AllPress Magazine", "press", "balanced", 86, 2_200_000L),
        SimulatedMediaOutletState("med_sonore", "Sonore Critique", "press", "critical", 88, 950_000L),
        SimulatedMediaOutletState("med_pulse", "Pulse Viral", "viral", "viral", 64, 3_400_000L),
        SimulatedMediaOutletState("med_freq", "Fréquence Capitale", "radio", "mainstream", 80, 2_800_000L),
        SimulatedMediaOutletState("med_vanguard", "Avant-Garde Notes", "press", "prestige", 82, 680_000L)
    )

    private fun buildInitialWorldCohortPool(dayOffset: Int): WorldCohortPoolState {
        val cohorts = listOf(
            WorldCohortEntry("coh_pop_eu", "Europe", "pop", 520, 58, 0.58, 2, 4_200_000L),
            WorldCohortEntry("coh_rap_fr", "France / BeLux", "rap", 610, 61, 0.68, 3, 5_100_000L),
            WorldCohortEntry("coh_rnb_uk", "UK / Atlantique", "rnb", 320, 57, 0.44, 1, 2_400_000L),
            WorldCohortEntry("coh_afro_intl", "Afrique / Monde", "afro", 410, 62, 0.42, 5, 3_900_000L),
            WorldCohortEntry("coh_electro_de", "Berlin / Ibiza", "electro", 380, 59, 0.52, 0, 2_800_000L),
            WorldCohortEntry("coh_indie_na", "Amérique du Nord", "indie", 310, 55, 0.39, -1, 1_750_000L),
            WorldCohortEntry("coh_rock_uk", "Scène Live", "rock", 250, 53, 0.34, -2, 1_200_000L)
        )
        return WorldCohortPoolState(
            totalSimulatedPoolArtists = cohorts.sumOf { it.artistCount },
            cohorts = cohorts,
            globalCompetitionIndex = 1.0,
            lastUpdatedDay = dayOffset,
            breakoutPromotionsCount = 0
        )
    }
}
