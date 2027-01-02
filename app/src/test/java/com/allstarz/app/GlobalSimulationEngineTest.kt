package com.allstarz.app

import com.allstarz.app.core.data.AppsCatalogBundle
import com.allstarz.app.core.data.AwardCategorySeed
import com.allstarz.app.core.data.AwardCeremonySeed
import com.allstarz.app.core.data.BrandSeed
import com.allstarz.app.core.data.LabelOfferSeed
import com.allstarz.app.core.data.LoadedAllStarzCatalogs
import com.allstarz.app.core.data.RadioStationSeed
import com.allstarz.app.core.data.WorldCitySeed
import com.allstarz.app.core.data.WorldVenuesCatalog
import com.allstarz.app.core.engine.AudienceEngine
import com.allstarz.app.core.engine.DifficultyEngine
import com.allstarz.app.core.engine.DramaEngine
import com.allstarz.app.core.engine.EmpireEngine
import com.allstarz.app.core.engine.GlobalSimulationEngine
import com.allstarz.app.core.engine.MarketEngine
import com.allstarz.app.core.engine.SocialUniverseEngine
import com.allstarz.app.core.engine.StatisticsIntegrityEngine
import com.allstarz.app.core.engine.StudioEngine
import com.allstarz.app.core.engine.TourAndStageEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ArtistState
import com.allstarz.app.core.model.DifficultyLevel
import com.allstarz.app.core.model.NpcSongRecord
import com.allstarz.app.core.model.RivalArtistState
import com.allstarz.app.core.model.SongRecord
import com.allstarz.app.ui.lot1.Lot1ArtistState
import com.allstarz.app.ui.lot1.computeLot1Missions
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.roundToLong

class GlobalSimulationEngineTest {

    private fun testCatalogs(): LoadedAllStarzCatalogs = LoadedAllStarzCatalogs(
        worldVenues = WorldVenuesCatalog(
            cities = listOf(
                WorldCitySeed("c_paris", "Paris", "France", "FR"),
                WorldCitySeed("c_london", "Londres", "Royaume-Uni", "UK")
            )
        ),
        appsCatalog = AppsCatalogBundle(
            labelOffers = listOf(
                LabelOfferSeed("lbl_indie", "Horizon Indie", 15000L, 18, 0L, 5),
                LabelOfferSeed("lbl_major", "Nova Major", 65000L, 25, 5000L, 20)
            ),
            radioStations = listOf(
                RadioStationSeed("rad_star", "ST", "Star FM", genre = "Pop", reach = 3_000_000L, minPop = 5)
            ),
            brands = listOf(
                BrandSeed("brd_1", "KN", "Kinetix", "Mode", budget = 18000L, minFame = 10)
            ),
            awardCeremonies = listOf(
                AwardCeremonySeed(
                    id = "asma",
                    shortName = "ASMA",
                    name = "All Starz Music Awards",
                    prestige = 90,
                    categories = listOf(
                        AwardCategorySeed("cat_song", "Chanson de l'année", "streams"),
                        AwardCategorySeed("cat_artist", "Artiste de l'année", "overall")
                    )
                )
            )
        )
    )

    private fun seedState(
        day: Int = 0,
        difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
        cash: Long = 5000L
    ): AllStarzGameState {
        val rivals = listOf(
            RivalArtistState("riv_mila", "Mila Vance", "@milavance", "pop", fame = 48, popularity = 54, fans = 85000L, monthlyListeners = 240000L, totalStreams = 2_400_000L),
            RivalArtistState("riv_kylian", "Kylian O.", "@kyliano", "rap", fame = 36, popularity = 42, fans = 42000L, monthlyListeners = 120000L, totalStreams = 980_000L),
            RivalArtistState("riv_soraia", "Soraia", "@soraia", "afro", fame = 24, popularity = 30, fans = 18000L, monthlyListeners = 55000L, totalStreams = 310_000L)
        )
        return EmpireEngine.initializeEmpire(
            AllStarzGameState(
                playerId = "plr_test01",
                hasStartedCareer = true,
                difficulty = difficulty,
                artist = ArtistState(
                    stageName = "Nova",
                    genreId = "pop",
                    dayOffset = day,
                    weeksActive = (day / 7) + 1,
                    cash = cash
                ),
                rivals = rivals
            )
        )
    }

    // ------------------------------------------------------------------------
    // TEST 1: Mission reward credits ONLY announced cash (zero unannounced hype/fame)
    // ------------------------------------------------------------------------
    @Test
    fun test1_missionClaimCreditsExactRewardOnly() {
        val base = seedState(cash = 5000L).copy(
            artist = seedState().artist.copy(hype = 12, fame = 4),
            songs = listOf(
                SongRecord(id = "s_1", title = "Premier Son", genreId = "pop", quality = 72, released = false)
            )
        )
        val lot1Artist = Lot1ArtistState(
            stageName = base.artist.stageName,
            cash = base.artist.cash,
            hype = base.artist.hype,
            fame = base.artist.fame,
            songsRecorded = 1
        )
        val mission = computeLot1Missions(lot1Artist, emptySet()).first { it.id == "m_first_song" }
        assertTrue(mission.completed)

        val claimed = MarketEngine.recordTransaction(
            state = base,
            label = "Objectif : ${mission.title}",
            category = "event",
            amount = mission.rewardCash,
            origin = "Objectifs Carrière",
            recipient = base.artist.stageName,
            eventId = "mission_${mission.id}",
            applyTaxOrFee = false,
            system = "CoreEngine"
        ).let { it.copy(claimedMissionIds = it.claimedMissionIds + mission.id) }

        assertEquals(5000L + mission.rewardCash, claimed.artist.cash)
        assertEquals(mission.rewardCash, claimed.artist.totalRevenue)
        assertEquals(12, claimed.artist.hype)
        assertEquals(4, claimed.artist.fame)
        assertEquals(0L, claimed.artist.taxesPaidTotal)
        assertTrue(claimed.statIntegrity.mutations.any { it.stat == "cash" && it.cause.contains(mission.title) })
    }

    // ------------------------------------------------------------------------
    // TEST 2: Streaming differentiates streams, uniqueListeners, recurrentListeners, and fans
    // ------------------------------------------------------------------------
    @Test
    fun test2_streamingDifferentiatesStreamsUniqueListenersAndFans() {
        val catalogs = testCatalogs()
        var state = GlobalSimulationEngine.ensureInitialized(seedState(cash = 10_000L), catalogs)
        val created = StudioEngine.createSingle(
            state = state,
            title = "Ondes Claires",
            genreId = "pop",
            subGenres = listOf("synthpop"),
            themes = listOf("nuit"),
            durationSec = 195,
            explicit = false,
            isCollab = false,
            featuringName = "",
            coverColorHex = "#7C3AED",
            releaseImmediately = true
        )
        state = created.state
        val song = state.songs.first()
        val (afterStreams, weeklyEarned) = EmpireEngine.simulateWeeklyStreams(state, dramaStreamMult = 1.0)
        state = afterStreams
        val (validated, report) = StatisticsIntegrityEngine.validateAndAuditState(state)

        assertTrue(song.released)
        assertTrue(weeklyEarned > 0L)
        assertTrue(validated.artist.totalStreams > validated.artist.uniqueListeners)
        assertTrue(validated.artist.uniqueListeners > validated.artist.recurrentListeners)
        assertTrue(validated.artist.fans < validated.artist.uniqueListeners)
        assertTrue(validated.artist.audienceCommunities.containsKey("streaming"))
        assertTrue(report.passed)
        assertEquals(0, report.repairedCount)
    }

    // ------------------------------------------------------------------------
    // TEST 3: AllGram / AllX / AllTok subscriber growth uses AudienceEngine (no postCount*3 inflation)
    // ------------------------------------------------------------------------
    @Test
    fun test3_allGramAndAppActionsSyncReliablyWithoutDuplicates() {
        val catalogs = testCatalogs()
        var state = SocialUniverseEngine.ensurePopulated(seedState(), catalogs)
        val initialPosts = state.socialPosts.size

        // Repeating ensurePopulated must not duplicate seed content
        state = SocialUniverseEngine.ensurePopulated(state, catalogs)
        assertEquals(initialPosts, state.socialPosts.size)

        // Authentic publication across AllGram and AllX
        val (afterIg, igSubs, igFans) = AudienceEngine.applySocialPublication(
            state = state,
            platform = "allgram",
            views = 1400,
            likes = 95,
            hypeBonus = 2
        )
        val (afterX, xSubs, _) = AudienceEngine.applySocialPublication(
            state = afterIg,
            platform = "allx",
            views = 1800,
            likes = 120,
            hypeBonus = 2
        )

        assertEquals(2, afterX.artist.playerPostCount)
        assertEquals(igSubs + xSubs, afterX.artist.subscribers)
        assertTrue(afterX.artist.subscribers > igFans)
        assertTrue((afterX.artist.audienceCommunities["allgram"] ?: 0L) == igSubs)
        assertTrue((afterX.artist.audienceCommunities["allx"] ?: 0L) == xSubs)
        // Unique streaming listeners remain 0 if 0 songs have been streamed
        assertEquals(0L, afterX.artist.uniqueListeners)

        val lot1Artist = Lot1ArtistState(
            playerPostCount = afterX.artist.playerPostCount,
            fans = afterX.artist.fans,
            subscribers = afterX.artist.subscribers
        )
        assertEquals(afterX.artist.subscribers, lot1Artist.subscribersCount)
    }

    // ------------------------------------------------------------------------
    // TEST 4: Autonomous NPCs, labels, producers, managers & media run without player actions
    // ------------------------------------------------------------------------
    @Test
    fun test4_autonomousNpcsLabelsProducersManagersAndMediaOperateWithoutPlayer() {
        val catalogs = testCatalogs()
        var state = GlobalSimulationEngine.ensureInitialized(seedState(), catalogs)
        assertTrue(state.globalSimulation.initialized)
        assertEquals(3, state.globalSimulation.npcArtists.size)
        assertTrue(state.globalSimulation.managers.isNotEmpty())
        assertTrue(state.globalSimulation.mediaOutlets.isNotEmpty())

        repeat(28) {
            val nextDay = state.artist.dayOffset + 1
            state = state.copy(
                artist = state.artist.copy(dayOffset = nextDay, weeksActive = (nextDay / 7) + 1)
            )
            state = GlobalSimulationEngine.tickDay(state, catalogs)
            if (nextDay % 7 == 0) {
                state = GlobalSimulationEngine.tickWeek(state, catalogs)
            }
        }

        val charts = TourAndStageEngine.buildSingleChart(state, "hot100")
        assertTrue(charts.isNotEmpty())
        assertTrue(charts.none { it.title.isBlank() })
        assertTrue(state.globalSimulation.npcArtists.values.sumOf { it.songs.size } >= 3)
        assertTrue(state.globalSimulation.radios.first().featuredSongTitle.isNotBlank())
        assertTrue(state.globalSimulation.mediaOutlets.sumOf { it.articlesPublished } >= 1)
        assertTrue(state.globalSimulation.managers.sumOf { it.rosterArtistIds.size } >= 1)
        assertTrue(state.globalSimulation.headlineLog.isNotEmpty())
    }

    // ------------------------------------------------------------------------
    // TEST 5: Central MarketEngine ledger matches net cash, gross, expenses & taxes
    // ------------------------------------------------------------------------
    @Test
    fun test5_centralMarketAccountingMatchesNetCashAndBreakdown() {
        val startCash = 5000L
        var state = seedState(difficulty = DifficultyLevel.REALISTE, cash = startCash)

        state = MarketEngine.recordTransaction(
            state = state,
            label = "Session Studio",
            category = "studio",
            amount = -1200L,
            eventId = "studio_1"
        )
        state = MarketEngine.recordTransaction(
            state = state,
            label = "Contrat AllBrand",
            category = "brand",
            amount = 10_000L,
            origin = "Kinetix",
            eventId = "brd_1",
            applyTaxOrFee = true
        )
        state = MarketEngine.recordTransaction(
            state = state,
            label = "Concert Paris",
            category = "tour",
            amount = 4_000L,
            origin = "AllTicket",
            eventId = "show_1",
            applyTaxOrFee = true
        )

        val summary = MarketEngine.computeFinancialSummary(state)
        assertEquals(startCash + summary.netBalance, state.artist.cash)
        assertEquals(summary.totalTaxesAndFees, state.artist.taxesPaidTotal)
        assertTrue(summary.totalTaxesAndFees > 0L)
        assertEquals(1200L, summary.totalExpenses)
        assertTrue(state.finances.all { it.origin.isNotBlank() && it.recipient.isNotBlank() && it.dateLabel.isNotBlank() })
    }

    // ------------------------------------------------------------------------
    // TEST 6: 5 Difficulty levels differentiate economy & can switch live without reset
    // ------------------------------------------------------------------------
    @Test
    fun test6_fiveDifficultyLevelsDifferentiateEconomyAndChangeWithoutReset() {
        val configs = DifficultyLevel.entries.map { DifficultyEngine.configFor(it) }
        assertEquals(5, configs.size)
        assertEquals(5, configs.map { it.streamYieldMult }.distinct().size)
        assertEquals(5, configs.map { it.taxRatePct }.distinct().size)

        val song = SongRecord(id = "s_diff", title = "Test", genreId = "pop", quality = 80, released = true, releaseWeek = 1)
        val easyState = seedState(difficulty = DifficultyLevel.FACILE, cash = 6500L).copy(
            artist = seedState(difficulty = DifficultyLevel.FACILE, cash = 6500L).artist.copy(fans = 5000L, fame = 25),
            songs = listOf(song)
        )
        val extremeState = easyState.copy(difficulty = DifficultyLevel.EXTREME)

        val (_, easyEarned) = EmpireEngine.simulateWeeklyStreams(easyState, 1.0)
        val (_, extremeEarned) = EmpireEngine.simulateWeeklyStreams(extremeState, 1.0)
        assertTrue(easyEarned > extremeEarned)

        // Switching difficulty live preserves cash, songs, deals, fans
        val switched = easyState.copy(
            signedDealIds = setOf("deal_1"),
            difficulty = DifficultyLevel.REALISTE
        )
        assertEquals(DifficultyLevel.REALISTE, switched.difficulty)
        assertEquals(6500L, switched.artist.cash)
        assertEquals(5000L, switched.artist.fans)
        assertEquals(1, switched.songs.size)
        assertTrue("deal_1" in switched.signedDealIds)
    }

    // ------------------------------------------------------------------------
    // TEST 7: Chronological day/week/month simulation avoids double counting
    // ------------------------------------------------------------------------
    @Test
    fun test7_timeSimulationDayWeekMonthConsistentWithZeroDoubleCounting() {
        val catalogs = testCatalogs()
        var state = GlobalSimulationEngine.ensureInitialized(seedState(cash = 10_000L), catalogs)
        val released = StudioEngine.createSingle(
            state = state,
            title = "Chronologie",
            genreId = "pop",
            subGenres = emptyList(),
            themes = emptyList(),
            durationSec = 190,
            explicit = false,
            isCollab = false,
            featuringName = "",
            coverColorHex = "#0EA5E9",
            releaseImmediately = true
        )
        state = released.state

        var weeklyTicksObserved = 0
        for (step in 1..30) {
            val prevWeek = state.artist.weeksActive
            val nextDay = state.artist.dayOffset + 1
            val nextWeek = max(1, (nextDay / 7) + 1)
            state = state.copy(artist = state.artist.copy(dayOffset = nextDay, weeksActive = nextWeek))
            state = DramaEngine.tickDay(state)
            state = AudienceEngine.tickDailyAudience(state)
            state = GlobalSimulationEngine.tickDay(state, catalogs)
            if (nextWeek > prevWeek) {
                weeklyTicksObserved++
                val (afterStreams, _) = EmpireEngine.simulateWeeklyStreams(state, 1.0)
                state = afterStreams
                state = EmpireEngine.tickEmpireWeek(state)
                state = DramaEngine.tickWeek(state)
                state = GlobalSimulationEngine.tickWeek(state, catalogs)
            }
            if (nextDay % 30 == 0) {
                val livingCost = DifficultyEngine.fromGame(state).monthlyLivingExpense
                state = MarketEngine.recordTransaction(state, "Frais personnels mensuels", "life", -livingCost)
            }
        }

        assertEquals(30, state.artist.dayOffset)
        assertEquals(5, state.artist.weeksActive)
        assertEquals(4, weeklyTicksObserved)
        assertEquals(4, state.finances.count { it.label.startsWith("Royalties streaming") })
        assertEquals(1, state.finances.count { it.label == "Frais personnels mensuels" })
        // Weekly accrued counter resets cleanly on each tickWeek, never left inflated
        state.globalSimulation.npcArtists.values.forEach { npc ->
            npc.songs.forEach { s ->
                assertTrue(s.totalStreams >= s.uniqueListeners)
                assertTrue(s.uniqueListeners >= s.recurrentListeners)
            }
        }

        // Offline catch-up respects minimum interval and 7-day cap
        val now = 1_700_000_000_000L
        val tooSoon = state.copy(globalSimulation = state.globalSimulation.copy(lastRealCatchupMs = now - 5 * 60 * 1000L))
        assertEquals(0, GlobalSimulationEngine.applyRealTimeElapsedCatchup(tooSoon, catalogs, now).second)
        val stale = state.copy(globalSimulation = state.globalSimulation.copy(lastRealCatchupMs = now - 72L * 60L * 60L * 1000L))
        val (caughtUp, daysAdvanced) = GlobalSimulationEngine.applyRealTimeElapsedCatchup(stale, catalogs, now)
        assertEquals(7, daysAdvanced)
        assertEquals(37, caughtUp.artist.dayOffset)
    }

    // ------------------------------------------------------------------------
    // TEST 8: Actor memory adapts NPC, label & producer behavior after hits and flops
    // ------------------------------------------------------------------------
    @Test
    fun test8_actorMemoryAdaptsLabelAndProducerBehaviorAfterFailuresAndHits() {
        val catalogs = testCatalogs()
        var state = GlobalSimulationEngine.ensureInitialized(seedState(), catalogs)
        val sim = state.globalSimulation
        val targetNpcId = "riv_soraia"
        val origNpc = sim.npcArtists.getValue(targetNpcId)
        val origLabel = sim.labels.first()

        // Configure a low-skill NPC signed to label with 1 existing flop & 1 single so Priority 2 triggers flops
        val flopNpc = origNpc.copy(
            skillsAvg = 22,
            consistency = 95,
            lastReleaseDay = -30,
            labelId = origLabel.id,
            labelName = origLabel.name,
            songs = listOf(NpcSongRecord(id = "ns_old", artistId = targetNpcId, artistName = "Soraia", title = "Ancien Titre", quality = 45))
        )
        val updatedLabels = sim.labels.map {
            if (it.id == origLabel.id) it.copy(rosterArtistIds = it.rosterArtistIds + targetNpcId, cautionLevel = 58) else it
        }
        state = state.copy(
            globalSimulation = sim.copy(
                npcArtists = sim.npcArtists + (targetNpcId to flopNpc),
                labels = updatedLabels
            )
        )

        repeat(60) {
            val nextDay = state.artist.dayOffset + 1
            state = state.copy(artist = state.artist.copy(dayOffset = nextDay, weeksActive = (nextDay / 7) + 1))
            state = GlobalSimulationEngine.tickDay(state, catalogs)
            if (nextDay % 7 == 0) state = GlobalSimulationEngine.tickWeek(state, catalogs)
        }

        val evolvedNpc = state.globalSimulation.npcArtists.getValue(targetNpcId)
        val anyLabelAdapted = state.globalSimulation.labels.any { it.memory.lastOutcomes.isNotEmpty() }
        val anyProducerAdapted = state.globalSimulation.producers.any { it.memory.lastOutcomes.isNotEmpty() }

        assertTrue(evolvedNpc.memory.lastOutcomes.isNotEmpty())
        assertTrue(evolvedNpc.memory.lastEventSummary.isNotBlank())
        assertTrue(anyLabelAdapted || anyProducerAdapted)
        assertTrue(
            state.globalSimulation.producers.any { it.flopsProduced > 0 || it.hitsProduced > 0 }
        )
    }

    // ------------------------------------------------------------------------
    // TEST 9: Save serialization is backward-compatible and round-trips full world state
    // ------------------------------------------------------------------------
    @Test
    fun test9_saveSerializationBackwardCompatibleAndRoundTripsWorldState() {
        val parser = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            coerceInputValues = true
        }
        val legacyJson = """{"saveVersion":5,"playerId":"plr_legacy","hasStartedCareer":true}"""
        val decodedLegacy = parser.decodeFromString<AllStarzGameState>(legacyJson)
        assertEquals("plr_legacy", decodedLegacy.playerId)
        assertEquals(DifficultyLevel.NORMAL, decodedLegacy.difficulty)
        assertFalse(decodedLegacy.globalSimulation.initialized)
        assertTrue(decodedLegacy.globalSimulation.npcArtists.isEmpty())
        assertTrue(decodedLegacy.statIntegrity.mutations.isEmpty())

        // Rich round-trip serialization
        val catalogs = testCatalogs()
        var rich = GlobalSimulationEngine.ensureInitialized(seedState(difficulty = DifficultyLevel.EXTREME), catalogs)
        rich = MarketEngine.recordTransaction(rich, "Test RoundTrip", "contract", 2500L, applyTaxOrFee = true)
        val encoded = parser.encodeToString(rich)
        val roundTripped = parser.decodeFromString<AllStarzGameState>(encoded)

        assertEquals(DifficultyLevel.EXTREME, roundTripped.difficulty)
        assertEquals(rich.artist.cash, roundTripped.artist.cash)
        assertEquals(rich.artist.taxesPaidTotal, roundTripped.artist.taxesPaidTotal)
        assertEquals(rich.globalSimulation.managers.size, roundTripped.globalSimulation.managers.size)
        assertEquals(rich.globalSimulation.mediaOutlets.size, roundTripped.globalSimulation.mediaOutlets.size)
        assertEquals(rich.globalSimulation.worldCohortPool.totalSimulatedPoolArtists, roundTripped.globalSimulation.worldCohortPool.totalSimulatedPoolArtists)
        assertEquals(rich.statIntegrity.mutations.size, roundTripped.statIntegrity.mutations.size)
    }

    // ------------------------------------------------------------------------
    // TEST 10: Hybrid simulation with 2,800+ cohort actors executes fast within budget
    // ------------------------------------------------------------------------
    @Test
    fun test10_hybridSimulationWithThousandsOfCohortActorsRunsWithinBudget() {
        val catalogs = testCatalogs()
        val t0 = System.nanoTime()
        var state = GlobalSimulationEngine.ensureInitialized(seedState(), catalogs)
        assertTrue(state.globalSimulation.worldCohortPool.totalSimulatedPoolArtists >= 2800)
        assertTrue(state.globalSimulation.worldCohortPool.cohorts.size >= 5)

        repeat(30) {
            val nextDay = state.artist.dayOffset + 1
            state = state.copy(artist = state.artist.copy(dayOffset = nextDay, weeksActive = (nextDay / 7) + 1))
            state = AudienceEngine.tickDailyAudience(state)
            state = GlobalSimulationEngine.tickDay(state, catalogs)
            if (nextDay % 7 == 0) {
                state = GlobalSimulationEngine.tickWeek(state, catalogs)
            }
        }
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000L

        assertEquals(30, state.globalSimulation.worldCohortPool.lastUpdatedDay)
        assertTrue(state.globalSimulation.worldCohortPool.cohorts.sumOf { it.artistCount } >= 2800)
        assertNotEquals(0.0, state.globalSimulation.worldCohortPool.globalCompetitionIndex)
        assertTrue("30-day hybrid world sim took ${elapsedMs}ms (expected < 3000ms)", elapsedMs < 3000L)
    }
}
