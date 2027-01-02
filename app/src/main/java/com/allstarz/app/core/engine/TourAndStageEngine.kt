package com.allstarz.app.core.engine

import com.allstarz.app.core.data.StageCatalogBundle
import com.allstarz.app.core.data.WorldCitySeed
import com.allstarz.app.core.data.WorldVenueSeed
import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.StageDesignState
import com.allstarz.app.core.model.StageElementInstance
import com.allstarz.app.core.model.StreamNewsRecord
import com.allstarz.app.core.model.TourRecord
import com.allstarz.app.core.model.TourStopRecord
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * LOT 4 Complete Tour, AllTicket, Charts & AllStage Engine.
 */
data class StageMetricsSummary(
    val buildCost: Long,
    val transportCost: Long,
    val installCost: Long,
    val totalBudget: Long,
    val totalCrew: Int,
    val totalPowerKw: Float,
    val visualImpact: Int,
    val compatibleWithVenue: Boolean,
    val compatibilityNote: String
)

data class ChartRow(
    val rank: Int,
    val title: String,
    val artistName: String,
    val score: Long,
    val deltaText: String,
    val isPlayer: Boolean
)

object TourAndStageEngine {
    val TOUR_TYPES = listOf(
        "national_tour" to "National Tour",
        "european_tour" to "European Tour",
        "world_tour" to "World Tour",
        "album_tour" to "Album Tour",
        "festival_tour" to "Festival Tour",
        "residency" to "Résidence",
        "mini_tour" to "Mini Tour"
    )

    val SINGLE_CHARTS = listOf(
        "hot100" to "Hot 100",
        "global200" to "Global 200",
        "streaming" to "Streaming",
        "sales" to "Ventes",
        "radio" to "Radio",
        "viral" to "Viral",
        "emerging" to "Émergents"
    )

    val ALBUM_CHARTS = listOf(
        "alb200" to "Top 200",
        "alb_stream" to "Streaming",
        "alb_sales" to "Ventes",
        "alb_pop" to "Pop",
        "alb_rap" to "Rap",
        "alb_rnb" to "R&B",
        "alb_intl" to "International"
    )

    fun haversineKm(c1: WorldCitySeed, c2: WorldCitySeed): Double {
        val r = 6371.0
        val dLat = Math.toRadians(c2.lat - c1.lat)
        val dLng = Math.toRadians(c2.lng - c1.lng)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(c1.lat)) * cos(Math.toRadians(c2.lat)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c * 10).roundToInt() / 10.0
    }

    fun computeStageMetrics(design: StageDesignState, catalog: StageCatalogBundle): StageMetricsSummary {
        var build = 0L
        var transport = 0L
        var install = 0L
        var crew = 0
        var power = 0f
        var impact = 0
        design.elements.filterNot { it.hidden }.forEach { el ->
            val seed = catalog.elements.firstOrNull { it.type == el.type }
            build += seed?.buildCost ?: 2500L
            transport += seed?.transportCost ?: 750L
            install += seed?.installCost ?: 600L
            crew += seed?.crew ?: 1
            power += seed?.powerKw ?: 2f
            impact += seed?.impact ?: 3
        }
        val maxPower = when (design.showroomEnvId) {
            "stadium" -> 420f
            "festival" -> 360f
            "arena" -> 220f
            else -> 110f
        }
        val compatible = power <= maxPower
        val note = if (compatible) {
            "Compatible ${design.showroomEnvId.uppercase()} (${power.roundToInt()}/${maxPower.roundToInt()} kW)"
        } else {
            "Puissance élevée (${power.roundToInt()}/${maxPower.roundToInt()} kW)"
        }
        return StageMetricsSummary(
            buildCost = build,
            transportCost = transport,
            installCost = install,
            totalBudget = build + transport + install,
            totalCrew = crew,
            totalPowerKw = power,
            visualImpact = impact.coerceIn(0, 100),
            compatibleWithVenue = compatible,
            compatibilityNote = note
        )
    }

    fun applyStageTemplate(templateId: String, catalog: StageCatalogBundle): StageDesignState {
        val tpl = catalog.templates.firstOrNull { it.id == templateId } ?: catalog.templates.firstOrNull()
        val accent = catalog.palettes.firstOrNull { it.id == (tpl?.paletteId ?: "midnight_cyan") }?.accent ?: "#38BDF8"
        val lightPreset = catalog.lightingPresets.firstOrNull { it.id == (tpl?.lightingPresetId ?: "arena_electric") }
        val items = mutableListOf<StageElementInstance>()
        fun add(
            type: String,
            x: Float,
            y: Float,
            z: Float,
            color: String = accent,
            rotDeg: Float = 0f,
            ledPreset: String = "aurora_pulse",
            ledCustomText: String = "",
            ledColorA: String = accent,
            ledColorB: String = lightPreset?.secondaryColor ?: "#8B5CF6"
        ) {
            val s = catalog.elements.firstOrNull { it.type == type } ?: return
            items += StageElementInstance(
                id = "el_${UUID.randomUUID().toString().take(6)}",
                type = s.type,
                category = s.category,
                label = s.label,
                x = x, y = y, z = z,
                w = s.w, h = s.h, d = s.d,
                rotationDeg = rotDeg,
                colorHex = color,
                material = s.material,
                shape = s.shape,
                ledPreset = ledPreset,
                ledBrightness = 1.15f,
                ledCustomText = ledCustomText,
                ledColorA = ledColorA,
                ledColorB = ledColorB,
                lightEnabled = true,
                lightIntensity = 1.55f,
                lightRange = 14f,
                lightAngle = 28f
            )
        }
        when (templateId) {
            "dome_360" -> {
                add("stage_360_ring", 0f, 0f, 0f, "#334155")
                add("platform_circular", 0f, 0.45f, 0f, accent)
                add("led_suspended", 0f, 5.2f, 0f, accent, ledPreset = "gold_monolith", ledCustomText = "WORLD TOUR 360°", ledColorA = "#FACC15", ledColorB = "#B45309")
                add("spotlight", -5f, 5.8f, -4f, "#A855F7")
                add("spotlight", 5f, 5.8f, -4f, "#A855F7")
                add("spotlight", -5f, 5.8f, 4f, accent)
                add("spotlight", 5f, 5.8f, 4f, accent)
                add("light_bar", 0f, 4.8f, 3.8f, accent)
            }
            "festival_mega" -> {
                add("platform_main", 0f, 0f, -2f, "#334155")
                add("runway_t", 0f, 0f, 4.2f, "#475569")
                add("truss_frame", 0f, 0f, -5.8f, "#94A3B8")
                add("led_monumental", 0f, 1.4f, -6.2f, accent, ledPreset = "neon_grid", ledCustomText = "FESTIVAL LIVE", ledColorA = "#38BDF8", ledColorB = "#EC4899")
                add("led_side", -11.5f, 2.2f, -3.5f, "#A855F7", rotDeg = 22f, ledPreset = "aurora_pulse", ledColorA = "#22D3EE", ledColorB = "#A855F7")
                add("led_side", 11.5f, 2.2f, -3.5f, "#A855F7", rotDeg = -22f, ledPreset = "aurora_pulse", ledColorA = "#22D3EE", ledColorB = "#A855F7")
                add("fx_beam", -6f, 0.9f, -1f, "#F97316")
                add("fx_beam", 6f, 0.9f, -1f, "#F97316")
                add("spotlight", -7.2f, 8.6f, -5.2f, "#22D3EE")
                add("spotlight", 7.2f, 8.6f, -5.2f, "#E879F9")
                add("av_speaker_line", -9.5f, 2.8f, -2.5f, "#1E293B")
                add("av_speaker_line", 9.5f, 2.8f, -2.5f, "#1E293B")
            }
            "intimate_club" -> {
                add("platform_main", 0f, 0f, -1f, "#312E81")
                add("led_rect", 0f, 2.4f, -4.4f, accent, ledPreset = "crimson_beat", ledCustomText = "LIVE SESSION", ledColorA = "#F43F5E", ledColorB = "#FB7185")
                add("light_tower", -5.2f, 0f, -2.6f, accent)
                add("light_tower", 5.2f, 0f, -2.6f, accent)
                add("spotlight", -2.5f, 4.8f, -3f, "#FACC15")
                add("spotlight", 2.5f, 4.8f, -3f, "#FACC15")
            }
            "monumental_stadium" -> {
                add("platform_main", 0f, 0f, -2.5f, "#334155")
                add("runway_cross", 0f, 0f, 4.5f, "#475569")
                add("arch_monumental", 0f, 0f, -5.2f, accent)
                add("led_giant_back", 0f, 2.2f, -6.4f, accent, ledPreset = "aurora_pulse", ledCustomText = "ALL STARZ STADIUM", ledColorA = "#38BDF8", ledColorB = "#8B5CF6")
                add("led_floor", 0f, 1.15f, 2.4f, accent, ledPreset = "neon_grid", ledColorA = "#38BDF8", ledColorB = "#EC4899")
                add("tower_lateral", -9.5f, 0f, -2.5f, "#94A3B8")
                add("tower_lateral", 9.5f, 0f, -2.5f, "#94A3B8")
                add("spotlight", -7.5f, 9.2f, -4.8f, "#38BDF8")
                add("spotlight", 7.5f, 9.2f, -4.8f, "#A855F7")
                add("av_speaker_line", -9.5f, 5.2f, -1.5f, "#1E293B")
                add("av_speaker_line", 9.5f, 5.2f, -1.5f, "#1E293B")
            }
            "blank" -> add("platform_main", 0f, 0f, 0f, "#334155")
            else -> {
                add("platform_main", 0f, 0f, -1.5f, "#334155")
                add("runway", 0f, 0f, 3.8f, "#475569")
                add("truss_frame", 0f, 0f, -5.4f, "#94A3B8")
                add("led_giant_back", 0f, 1.8f, -5.8f, accent, ledPreset = "aurora_pulse", ledCustomText = "ALL STARZ TOUR", ledColorA = "#0EA5E9", ledColorB = "#8B5CF6")
                add("led_circular", 0f, 6.0f, -4.4f, "#FACC15", ledPreset = "gold_monolith", ledColorA = "#FACC15", ledColorB = "#B45309")
                add("spotlight", -5.8f, 8.6f, -4.6f, "#38BDF8")
                add("spotlight", 5.8f, 8.6f, -4.6f, "#A855F7")
                add("av_speaker_line", -7.5f, 3.2f, -2f, "#1E293B")
                add("av_speaker_line", 7.5f, 3.2f, -2f, "#1E293B")
                add("light_bar", 0f, 7.2f, -4.6f, accent)
            }
        }
        return StageDesignState(
            name = tpl?.name ?: "Scène Principale",
            templateId = templateId,
            paletteId = tpl?.paletteId ?: "midnight_cyan",
            lightingPresetId = tpl?.lightingPresetId ?: "arena_electric",
            showroomEnvId = when (tpl?.recommendedFor) {
                "stade" -> "stadium"
                "festival" -> "festival"
                else -> "arena"
            },
            beamMode = "slow_sweep",
            motionPlaying = true,
            lightingExposure = lightPreset?.exposure ?: 1.08f,
            lightingFogDensity = lightPreset?.fogDensity ?: 0.018f,
            elements = items
        )
    }

    fun buildSingleChart(state: AllStarzGameState, chartId: String): List<ChartRow> {
        val rows = mutableListOf<ChartRow>()
        state.songs.filter { it.released }.forEach { s ->
            val score = when (chartId) {
                "streaming", "global200" -> s.weeklyStreams
                "sales" -> s.digitalSales * 120L
                "radio" -> s.radioAirplay + (s.weeklyStreams / 8L)
                "viral" -> (s.viralScore * 1400L) + (s.weeklyStreams / 6L)
                else -> ((s.weeklyStreams * 0.50) + (s.radioAirplay * 0.25) + (s.digitalSales * 15L) + (s.viralScore * 450L)).roundToLong()
            }.coerceAtLeast(100L)
            rows += ChartRow(0, s.title, state.artist.stageName, score, "+${(s.viralScore / 8).coerceAtLeast(1)}", true)
        }

        val simNpcs = state.globalSimulation.npcArtists
        if (simNpcs.isNotEmpty()) {
            val allNpcSongs = simNpcs.values.flatMap { it.songs }
            allNpcSongs.forEach { s ->
                if (chartId == "emerging") {
                    val npc = simNpcs[s.artistId]
                    if ((npc?.popularity?.notoriety ?: 50) > 35) return@forEach
                }
                val score = when (chartId) {
                    "streaming", "global200" -> if (chartId == "global200") (s.weeklyStreams * 1.12).roundToLong() else s.weeklyStreams
                    "sales" -> s.digitalSales * 120L
                    "radio" -> s.radioAirplay + (s.weeklyStreams / 8L)
                    "viral" -> (s.viralScore * 1400L) + (s.weeklyStreams / 6L)
                    else -> ((s.weeklyStreams * 0.50) + (s.radioAirplay * 0.25) + (s.digitalSales * 15L) + (s.viralScore * 450L)).roundToLong()
                }.coerceAtLeast(120L)
                val delta = when {
                    s.isBreakout -> "+${3 + (s.viralScore % 5)}"
                    s.lifecyclePhase == "croissance" || s.lifecyclePhase == "pic" -> "+${1 + (s.viralScore % 3)}"
                    s.lifecyclePhase == "declin" -> "-${1 + (s.quality % 2)}"
                    else -> "="
                }
                rows += ChartRow(0, s.title, s.artistName, score, delta, false)
            }
            // Also include live online multiplayer rivals (plr_*) that are not local NPCs
            state.rivals.filter { it.id.startsWith("plr_") }.forEachIndexed { idx, r ->
                val base = (r.monthlyListeners / 4L) + (r.fame * 900L)
                rows += ChartRow(0, "Hit Live #${idx + 1}", r.name, max(500L, base), "=", false)
            }
        } else {
            state.rivals.forEachIndexed { idx, r ->
                val base = (r.monthlyListeners / 4L) + (r.fame * 900L)
                val mult = when (chartId) {
                    "global200" -> 1.15
                    "sales" -> 0.55
                    "radio" -> 0.85
                    "viral" -> 0.72 + ((idx % 4) * 0.14)
                    else -> 1.0
                }
                val score = max(500L, (base * mult).roundToLong())
                val title = listOf("Nuit Électrique", "Horizon", "Mirage", "Crown", "Velours", "Eclipse", "Pulse", "Aurore", "Solstice", "Nomade", "Nebula", "Flash")[idx % 12]
                rows += ChartRow(0, title, r.name, score, if (idx % 3 == 0) "+${1 + (idx % 4)}" else if (idx % 3 == 1) "=" else "-1", false)
            }
        }
        return rows.sortedByDescending { it.score }.take(50).mapIndexed { i, row -> row.copy(rank = i + 1) }
    }

    fun buildAlbumChart(state: AllStarzGameState, chartId: String): List<ChartRow> {
        val rows = mutableListOf<ChartRow>()
        state.projects.forEach { p ->
            val genreMatch = when (chartId) {
                "alb_pop" -> p.genreId.equals("pop", true)
                "alb_rap" -> p.genreId in listOf("rap", "hiphop", "urban", "trap")
                "alb_rnb" -> p.genreId.equals("rnb", true)
                else -> true
            }
            if (!genreMatch) return@forEach
            val base = when (chartId) {
                "alb_sales" -> p.salesCount * 140L
                "alb_stream" -> p.weeklyStreams
                else -> (p.totalStreams / 2L) + (p.trackIds.size * 1200L) + (p.salesCount * 40L)
            }
            rows += ChartRow(0, p.title, state.artist.stageName, max(400L, base), "+2", true)
        }

        val simNpcs = state.globalSimulation.npcArtists
        if (simNpcs.isNotEmpty()) {
            simNpcs.values.flatMap { it.albums }.forEach { alb ->
                val genreMatch = when (chartId) {
                    "alb_pop" -> alb.genreId.equals("pop", true)
                    "alb_rap" -> alb.genreId in listOf("rap", "hiphop", "urban", "trap")
                    "alb_rnb" -> alb.genreId.equals("rnb", true)
                    else -> true
                }
                if (!genreMatch) return@forEach
                val base = when (chartId) {
                    "alb_sales" -> alb.salesCount * 140L
                    "alb_stream" -> alb.weeklyStreams
                    else -> (alb.totalStreams / 2L) + (alb.songIds.size * 1200L) + (alb.salesCount * 40L)
                }
                rows += ChartRow(0, alb.title, alb.artistName, max(800L, base), "+1", false)
            }
            if (rows.count { !it.isPlayer } < 4) {
                // Supplement with emerging NPCs who haven't dropped a full album yet if a genre filter is tight
                state.rivals.filter { !it.id.startsWith("plr_") }.take(5).forEachIndexed { idx, r ->
                    if (rows.none { it.artistName == r.name }) {
                        val score = max(900L, (r.totalStreams / 8L) + (r.fame * 1200L))
                        rows += ChartRow(0, "EP ${r.name}", r.name, score, "=", false)
                    }
                }
            }
        } else {
            state.rivals.forEachIndexed { idx, r ->
                val score = max(1200L, (r.totalStreams / 6L) + (r.fame * 1800L))
                val albTitle = listOf("Éclat Nocturne", "Empire Vol. 2", "Après Minuit", "Chrome Hearts", "L’Aube", "Nova Era", "Velvet Room", "Grand Angle")[idx % 8]
                rows += ChartRow(0, albTitle, r.name, score, "=", false)
            }
        }
        return rows.sortedByDescending { it.score }.take(50).mapIndexed { i, row -> row.copy(rank = i + 1) }
    }

    /**
     * AllTicket ticket demand multiplier combining active drama/reputation modifiers.
     */
    fun getTicketMultiplier(state: AllStarzGameState): Double {
        return DramaEngine.getTicketDemandMultiplier(state).coerceIn(0.75, 1.25)
    }

    fun bookAndPlayShow(
        state: AllStarzGameState,
        city: WorldCitySeed,
        venue: WorldVenueSeed,
        standardPrice: Int,
        premiumPrice: Int,
        vipPrice: Int,
        backstagePrice: Int,
        openerName: String = "",
        openerCost: Long = 0L,
        sponsorName: String = "",
        sponsorBonus: Long = 0L,
        stageCatalog: StageCatalogBundle
    ): Pair<AllStarzGameState, String> {
        val stageMetrics = computeStageMetrics(state.stageDesign, stageCatalog)
        val priceAvg = (standardPrice * 0.62) + (premiumPrice * 0.22) + (vipPrice * 0.11) + (backstagePrice * 0.05)
        val demandBase = (state.artist.fans * 0.85) + (state.artist.fame * 180.0) + (state.artist.hype * 28.0) + (stageMetrics.visualImpact * 14.0)
        val pricePenalty = ((priceAvg - 48.0) / 140.0).coerceIn(-0.18, 0.55)
        val dramaMult: Double = getTicketMultiplier(state)
        val agencyFillBonus: Double = CareerEcosystemEngine.getAgencyTourFillBonus(state)
        val agencyCostDiscount: Double = CareerEcosystemEngine.getAgencyTourCostDiscount(state)
        val randomFactor: Double = 0.9 + Random.nextDouble() * 0.24
        val rawDemand: Double = max(45.0, demandBase * (1.0 - pricePenalty) * dramaMult * agencyFillBonus * randomFactor)
        val ticketsSold = rawDemand.roundToInt().coerceIn(25, venue.capacity)
        val sellRatio = ticketsSold.toDouble() / max(1, venue.capacity)

        val gross = (
            (ticketsSold * 0.62 * standardPrice) +
                (ticketsSold * 0.22 * premiumPrice) +
                (ticketsSold * 0.11 * vipPrice) +
                (ticketsSold * 0.05 * backstagePrice)
            ).roundToLong()
        val merch = (ticketsSold * (4.5 + Random.nextDouble() * 5.0)).roundToLong()
        val discountedRent = (venue.rent * (1.0 - agencyCostDiscount)).roundToLong()
        val costs = discountedRent + openerCost + (stageMetrics.transportCost / 4L)
        val netProfit = (gross + merch + sponsorBonus) - costs
        val rating = (58 + (state.artist.skills.stage * 0.22) + (stageMetrics.visualImpact * 0.15) + (sellRatio * 14)).roundToInt().coerceIn(50, 99)

        val stop = TourStopRecord(
            id = "stp_${UUID.randomUUID().toString().take(8)}",
            city = city.name,
            country = city.country,
            venueName = venue.name,
            capacity = venue.capacity,
            rentCost = venue.rent,
            standardPrice = standardPrice,
            premiumPrice = premiumPrice,
            vipPrice = vipPrice,
            backstagePrice = backstagePrice,
            openerName = openerName,
            sponsorName = sponsorName,
            ticketsSold = ticketsSold,
            grossRevenue = gross,
            merchRevenue = merch,
            netProfit = netProfit,
            rating = rating,
            played = true,
            dayOffset = state.artist.dayOffset
        )

        val existingTour = state.tours.firstOrNull { it.status == "active" }
        val updatedTours = if (existingTour != null) {
            state.tours.map { t ->
                if (t.id == existingTour.id) {
                    t.copy(
                        stops = listOf(stop) + t.stops,
                        totalRevenue = t.totalRevenue + gross + merch + sponsorBonus,
                        totalProfit = t.totalProfit + netProfit,
                        totalTicketsSold = t.totalTicketsSold + ticketsSold
                    )
                } else t
            }
        } else {
            listOf(
                TourRecord(
                    id = "tr_${UUID.randomUUID().toString().take(8)}",
                    name = "${state.artist.stageName} Live Tour",
                    typeId = "world_tour",
                    stops = listOf(stop),
                    totalRevenue = gross + merch + sponsorBonus,
                    totalProfit = netProfit,
                    totalTicketsSold = ticketsSold
                )
            ) + state.tours
        }

        val gainFans = max(25L, (ticketsSold * 0.14).roundToLong())
        val gainSubscribers = max(10L, (ticketsSold * 0.06).roundToLong())
        var next = MarketEngine.recordTransaction(
            state = state,
            label = "Concert ${city.name} (${venue.name})",
            category = "tour",
            amount = netProfit,
            origin = "AllTicket Live · ${city.name}",
            recipient = if (netProfit >= 0L) state.artist.stageName else venue.name,
            applyTaxOrFee = netProfit > 0L,
            eventId = stop.id,
            system = "TourAndStageEngine"
        )
        val liveCommunities = next.artist.audienceCommunities.toMutableMap()
        liveCommunities["live"] = (liveCommunities["live"] ?: 0L) + gainFans
        val beforeShow = next
        next = next.copy(
            tours = updatedTours,
            artist = next.artist.copy(
                concertsPlayed = next.artist.concertsPlayed + 1,
                fans = next.artist.fans + gainFans,
                subscribers = next.artist.subscribers + gainSubscribers,
                audienceCommunities = liveCommunities,
                fame = (next.artist.fame + if (sellRatio >= 0.85) 3 else 1).coerceIn(0, 100),
                hype = (next.artist.hype + 6).coerceIn(0, 100),
                energy = (next.artist.energy - 14).coerceAtLeast(0),
                skills = next.artist.skills.copy(stage = (next.artist.skills.stage + 2).coerceAtMost(100))
            ),
            streamNews = (listOf(
                StreamNewsRecord(
                    id = "show_${System.currentTimeMillis()}",
                    title = "Concert à ${city.name} · ${(sellRatio * 100).roundToInt()}% rempli",
                    detail = "${venue.name} · Note $rating/100 · +$gainFans fans",
                    dateLabel = "J${state.artist.dayOffset + 1}",
                    category = "tour",
                    deltaText = "${if (netProfit >= 0) "+" else ""}$netProfit €"
                )
            ) + next.streamNews).take(40)
        )
        next = StatisticsIntegrityEngine.recordArtistAudit(beforeShow, next, "Concert ${city.name}", stop.id, "TourAndStageEngine")
        next = IndustryBus.emit(next, "concert.completed", "TourEngine", "show_${stop.id}", "${city.name} ($ticketsSold/${venue.capacity})").first
        return next to "Show joué à ${city.name} : $ticketsSold/${venue.capacity} billets · ${if (netProfit >= 0) "+" else ""}$netProfit € (Note $rating/100)"
    }
}
