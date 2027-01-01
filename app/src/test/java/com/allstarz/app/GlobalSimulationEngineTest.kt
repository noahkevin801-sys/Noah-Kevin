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
import com.allstarz.app.core.engine.EmpireEngine
import com.allstarz.app.core.engine.GlobalSimulationEngine
import com.allstarz.app.core.engine.TourAndStageEngine
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ArtistState
import com.allstarz.app.core.model.RivalArtistState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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

    private fun seedState(day: Int = 0): AllStarzGameState {
        val rivals = listOf(
            RivalArtistState("riv_mila", "Mila Vance", "@milavance", "pop", fame = 48, popularity = 54, fans = 85000L, monthlyListeners = 240000L, totalStreams = 2_400_000L),
            RivalArtistState("riv_kylian", "Kylian O.", "@kyliano", "rap", fame = 36, popularity = 42, fans = 42000L, monthlyListeners = 120000L, totalStreams = 980_000L),
            RivalArtistState("riv_soraia", "Soraia", "@soraia", "afro", fame = 24, popularity = 30, fans = 18000L, monthlyListeners = 55000L, totalStreams = 310_000L)
        )
        return EmpireEngine.initializeEmpire(
            AllStarzGameState(
                playerId = "plr_test01",
                hasStartedCareer = true,
                artist = ArtistState(stageName = "Nova", genreId = "pop", dayOffset = day, weeksActive = (day / 7) + 1),
                rivals = rivals
            )
        )
    }

    @Test
    fun legacySaveJsonWithoutGlobalSimulationDeserializesSafely() {
        val legacyJson = """{"saveVersion":5,"playerId":"plr_legacy","hasStartedCareer":true}"""
        val parser = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            coerceInputValues = true
        }
        val decoded = parser.decodeFromString<AllStarzGameState>(legacyJson)
        assertEquals("plr_legacy", decoded.playerId)
        assertEquals(false, decoded.globalSimulation.initialized)
        assertTrue(decoded.globalSimulation.npcArtists.isEmpty())
    }

    @Test
    fun simulationPopulatesRealNpcCatalogsAndAutonomousCharts() {
        val catalogs = testCatalogs()
        var state = GlobalSimulationEngine.ensureInitialized(seedState(), catalogs)
        assertTrue(state.globalSimulation.initialized)
        assertEquals(3, state.globalSimulation.npcArtists.size)

        repeat(21) { i ->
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
    }

    @Test
    fun offlineCatchupRespectsBoundsAndMinimumInterval() {
        val catalogs = testCatalogs()
        val now = 1_700_000_000_000L
        val initialized = GlobalSimulationEngine.ensureInitialized(seedState(), catalogs)
            .copy(hasStartedCareer = true)
            .let { it.copy(globalSimulation = it.globalSimulation.copy(lastRealCatchupMs = now - 5 * 60 * 1000L)) }

        val (_, skippedDays) = GlobalSimulationEngine.applyRealTimeElapsedCatchup(initialized, catalogs, now)
        assertEquals(0, skippedDays)

        val staleState = initialized.copy(
            globalSimulation = initialized.globalSimulation.copy(lastRealCatchupMs = now - 48L * 60L * 60L * 1000L)
        )
        val (caughtUp, advancedDays) = GlobalSimulationEngine.applyRealTimeElapsedCatchup(staleState, catalogs, now)
        assertTrue(advancedDays in 1..7)
        assertEquals(advancedDays, caughtUp.artist.dayOffset)
    }
}
