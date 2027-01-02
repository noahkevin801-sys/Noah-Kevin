package com.allstarz.app.core.engine

import com.allstarz.app.core.model.AllStarzGameState
import com.allstarz.app.core.model.ArchiveEntry
import com.allstarz.app.core.model.CreativeCrisisActive
import com.allstarz.app.core.model.DealOfferRecord
import com.allstarz.app.core.model.EmpireState
import com.allstarz.app.core.model.FinanceEntry
import com.allstarz.app.core.model.HiredExecutive
import com.allstarz.app.core.model.MarketGenreState
import com.allstarz.app.core.model.Reputation6
import com.allstarz.app.core.model.RivalArtistState
import com.allstarz.app.core.model.StudioDna
import com.allstarz.app.core.model.TerritoryState
import com.allstarz.app.core.model.TimelineEntry
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Faithful Kotlin port of `starz-empire-engine.js` + core economy/streaming/competition
 * math from `script.js`.
 */
data class ExecutiveBonuses(
    val revMult: Double = 1.0,
    val qualityBonus: Int = 0,
    val costReductionPct: Int = 0,
    val streamMult: Double = 1.0,
    val repMult: Double = 1.0,
    val tourMult: Double = 1.0,
    val totalSalary: Long = 0L,
    val count: Int = 0
)

object EmpireEngine {
    const val STREAM_RATE_EURO = 0.0036

    fun initializeEmpire(state: AllStarzGameState): AllStarzGameState {
        val g = state.artist.genreId
        val baseRep = state.artist.reputation.coerceIn(10, 100)
        val week = state.artist.weeksActive.coerceAtLeast(1)

        val emp = EmpireState(
            dna = StudioDna(
                primaryGenre = g,
                secondaryGenre = when (g) {
                    "pop" -> "rnb"
                    "urban", "trap" -> "hiphop"
                    else -> "electro"
                },
                signatureName = "Signature ${g.replaceFirstChar { it.uppercase() }} Nocturne",
                warmth = 62,
                aggression = if (g == "urban" || g == "trap") 74 else 42,
                innovation = 58,
                mainstream = 64,
                coherence = 76
            ),
            labelName = "${state.artist.stageName} Records",
            trendPushGenre = g,
            marketLastWeek = week,
            marketGenres = listOf(
                MarketGenreState("pop", "Pop", 24, 2, "Populaire"),
                MarketGenreState("rap", "Rap / Hip-Hop", 26, 3, "Dominant"),
                MarketGenreState("rnb", "R&B / Soul", 13, 1, "Stable"),
                MarketGenreState("afro", "Afrobeats", 11, 5, "Émergent"),
                MarketGenreState("electro", "Électro", 14, 0, "Stable"),
                MarketGenreState("indie", "Indie / Alt", 7, -1, "Niche"),
                MarketGenreState("rock", "Rock", 5, -2, "En déclin")
            ),
            territories = EmpireCatalog.GLOBAL_TERRITORIES.associate { t ->
                t.id to TerritoryState(
                    id = t.id,
                    unlocked = t.id == "france",
                    presence = if (t.id == "france") 52 else 6,
                    demand = t.baseDemand,
                    listeners = if (t.id == "france") (state.artist.monthlyListeners * 0.85).roundToLong() else 0L
                )
            },
            dealOffers = buildInitialDealOffers(state.artist.fame, week),
            reputation6 = Reputation6(
                artistique = baseRep,
                commerciale = (baseRep - 4).coerceIn(5, 100),
                professionnelle = (baseRep + 2).coerceIn(5, 100),
                mediatique = ((baseRep + state.artist.fame) / 2).coerceIn(5, 100),
                internationale = (state.artist.fame * 0.7 + 10).roundToInt().coerceIn(5, 100),
                entrepreneuriale = (baseRep - 6).coerceIn(5, 100)
            ),
            timeline = listOf(
                TimelineEntry(
                    id = "tl_debut",
                    week = 1,
                    day = 0,
                    kind = "debut",
                    title = "Début de carrière de ${state.artist.stageName}",
                    detail = "Premiers pas dans l’industrie musicale ($g).",
                    impact = "Fondation"
                )
            ),
            archive = EmpireCatalog.INDUSTRY_ARCHIVE_SEED.map {
                ArchiveEntry(it.id, it.year, it.kind, it.title, it.artist, it.impact, isPlayer = false)
            }
        )

        return recomputeLegacyScore(state.copy(empire = emp))
    }

    fun buildInitialDealOffers(fame: Int, week: Int): List<DealOfferRecord> {
        val ts = System.currentTimeMillis()
        return listOf(
            DealOfferRecord(
                id = "deal_${ts}_1",
                kind = "brand",
                brandId = "brd_kinetix_wear",
                partner = "Kinetix Street",
                title = "Capsule Streetwear & Drop Fans",
                amount = 9500L + fame * 140L,
                durationWeeks = 6,
                obligations = "2 posts AllGram + mention tournée",
                week = week,
                endWeek = week + 6
            ),
            DealOfferRecord(
                id = "deal_${ts}_2",
                kind = "sync",
                partner = "Aurora Audio",
                title = "Licence Sync Publicité Audio",
                amount = 12000L + fame * 190L,
                durationWeeks = 8,
                obligations = "Droits non exclusifs sur 1 single",
                week = week,
                endWeek = week + 8
            ),
            DealOfferRecord(
                id = "deal_${ts}_3",
                kind = "distribution",
                partner = "Horizon Records",
                title = "Avance Distribution Europe",
                amount = 18000L + fame * 260L,
                durationWeeks = 12,
                obligations = "Partage 18% streaming sur 1 projet",
                royaltySharePct = 18,
                week = week,
                endWeek = week + 12
            )
        )
    }

    fun getExecutiveBonuses(emp: EmpireState): ExecutiveBonuses {
        var revMult = 1.0
        var qualityBonus = 0
        var costReduction = 0
        var streamMult = 1.0
        var repMult = 1.0
        var tourMult = 1.0
        var totalSalary = 0L
        var count = 0

        emp.board.forEach { (roleId, hired) ->
            count += 1
            totalSalary += hired.salary
            val sk = hired.skill / 100.0
            when (roleId) {
                "manager" -> revMult += 0.08 * sk
                "art_director" -> qualityBonus += (5.0 * sk).roundToInt()
                "cfo" -> costReduction += (11.0 * sk).roundToInt()
                "marketing" -> streamMult += 0.14 * sk
                "comms" -> repMult += 0.16 * sk
                "touring" -> tourMult += 0.18 * sk
            }
        }
        return ExecutiveBonuses(revMult, qualityBonus, costReduction, streamMult, repMult, tourMult, totalSalary, count)
    }

    fun adjustReputation6(
        state: AllStarzGameState,
        artistique: Int = 0,
        commerciale: Int = 0,
        professionnelle: Int = 0,
        mediatique: Int = 0,
        internationale: Int = 0,
        entrepreneuriale: Int = 0
    ): AllStarzGameState {
        val bon = getExecutiveBonuses(state.empire)
        fun applyDelta(base: Int, raw: Int): Int {
            val scaled = if (raw > 0) (raw * bon.repMult).roundToInt() else raw
            return (base + scaled).coerceIn(0, 100)
        }
        val r = state.empire.reputation6
        val nextR = r.copy(
            artistique = applyDelta(r.artistique, artistique),
            commerciale = applyDelta(r.commerciale, commerciale),
            professionnelle = applyDelta(r.professionnelle, professionnelle),
            mediatique = applyDelta(r.mediatique, mediatique),
            internationale = applyDelta(r.internationale, internationale),
            entrepreneuriale = applyDelta(r.entrepreneuriale, entrepreneuriale)
        )
        return state.copy(
            empire = state.empire.copy(reputation6 = nextR),
            artist = state.artist.copy(reputation = nextR.average())
        )
    }

    fun computeCatalogValue(state: AllStarzGameState): Long {
        val songVal = state.songs.sumOf { s ->
            (s.totalStreams * 0.012 + (if (s.released) s.quality * 18 else s.quality * 6)).roundToLong()
        }
        val rights = state.empire.rights
        val rightsMult = (rights.ownedMasterPct * 0.65 + rights.ownedPublishingPct * 0.35) / 100.0
        val acqVal = rights.acquiredCatalogs.sumOf { it.value }
        return (songVal * rightsMult + acqVal).roundToLong()
    }

    fun recomputeLegacyScore(state: AllStarzGameState): AllStarzGameState {
        val certs = state.songs.count { it.released && it.certification != "none" }
        val score = (
            min(250.0, state.artist.totalStreams / 45000.0) +
                certs * 18 +
                state.empire.awardsWinsCount * 35 +
                state.empire.influenceScore * 1.4 +
                state.empire.revivalsCount * 10 +
                min(80.0, state.artist.weeksActive * 1.5)
            ).roundToInt()
        val tier = when {
            score >= 500 -> "Légende Mondiale"
            score >= 300 -> "Icône Culturelle"
            score >= 160 -> "Poids Lourd"
            score >= 70 -> "Artiste Confirmé"
            else -> "Émergent"
        }
        return state.copy(
            empire = state.empire.copy(
                legacy = state.empire.legacy.copy(score = score, tier = tier)
            )
        )
    }

    fun getCertificationLevel(totalStreams: Long): String = when {
        totalStreams >= 10_000_000L -> "diamond"
        totalStreams >= 2_000_000L -> "multi_platinum"
        totalStreams >= 500_000L -> "platinum"
        totalStreams >= 100_000L -> "gold"
        totalStreams >= 25_000L -> "silver"
        totalStreams >= 10_000L -> "bronze"
        else -> "none"
    }

    fun getCertificationLabel(level: String): String = when (level) {
        "diamond" -> "Diamant"
        "multi_platinum" -> "Multi-Platine"
        "platinum" -> "Platine"
        "gold" -> "Or"
        "silver" -> "Argent"
        "bronze" -> "Bronze"
        else -> "Non certifié"
    }

    fun getLifecycleLabel(phase: String): String = when (phase) {
        "sortie" -> "Sortie"
        "croissance" -> "Croissance"
        "pic" -> "Pic d’écoutes"
        "stabilisation" -> "Stabilisation"
        "declin" -> "Déclin progressif"
        "redecouverte" -> "Redécouverte"
        else -> "Actif"
    }

    fun pushTimeline(
        state: AllStarzGameState,
        kind: String,
        title: String,
        detail: String,
        impact: String
    ): AllStarzGameState {
        val entry = TimelineEntry(
            id = "tl_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}",
            week = state.artist.weeksActive.coerceAtLeast(1),
            day = state.artist.dayOffset,
            kind = kind,
            title = title,
            detail = detail,
            impact = impact
        )
        return state.copy(
            empire = state.empire.copy(
                timeline = (listOf(entry) + state.empire.timeline).take(80)
            )
        )
    }

    fun addFinanceEntry(
        state: AllStarzGameState,
        label: String,
        category: String,
        amount: Long,
        applyTaxOrFee: Boolean = false,
        eventId: String = ""
    ): AllStarzGameState = MarketEngine.recordTransaction(
        state = state,
        label = label,
        category = category,
        amount = amount,
        applyTaxOrFee = applyTaxOrFee,
        eventId = eventId,
        system = "EmpireEngine"
    )

    fun setPublicPosture(state: AllStarzGameState, postureId: String): Pair<AllStarzGameState, String> {
        val meta = EmpireCatalog.PUBLIC_POSTURES.firstOrNull { it.id == postureId }
            ?: return state to "Posture invalide."
        if (state.empire.publicPosture == meta.id) {
            return state to "Posture « ${meta.label} » déjà active."
        }
        var next = state.copy(empire = state.empire.copy(publicPosture = meta.id))
        next = adjustReputation6(next, artistique = meta.artDelta, mediatique = meta.medDelta)
        next = pushTimeline(next, "image", "Posture publique : ${meta.label}", meta.effectLabel, "Médias")
        return next to "Image publique ajustée : ${meta.label} (${meta.effectLabel})."
    }

    fun hireExecutive(state: AllStarzGameState, roleId: String, candidateId: String): Pair<AllStarzGameState, String> {
        val role = EmpireCatalog.EXECUTIVE_ROLES.firstOrNull { it.id == roleId }
            ?: return state to "Poste invalide."
        val cand = role.candidates.firstOrNull { it.id == candidateId }
            ?: return state to "Candidat introuvable."
        val nextBoard = state.empire.board.toMutableMap()
        nextBoard[roleId] = HiredExecutive(roleId, cand.id, cand.name, cand.salary, cand.skill, cand.specialty)
        var next = state.copy(empire = state.empire.copy(board = nextBoard))
        next = pushTimeline(next, "board", "${cand.name} rejoint l’équipe", "${role.title} · ${cand.salary} €/sem", "Direction")
        val (emitted, _) = IndustryBus.emit(next, "empire.executive_hired", "EmpireEngine", summary = "${cand.name} recruté (${role.shortTitle})")
        return emitted to "${cand.name} recruté comme ${role.title} !"
    }

    fun tickEmpireWeek(state: AllStarzGameState): AllStarzGameState {
        var cur = state
        val week = cur.artist.weeksActive.coerceAtLeast(1)
        var emp = cur.empire

        // Complete expired brand deals
        val stillActive = mutableListOf<DealOfferRecord>()
        val endedDeals = mutableListOf<DealOfferRecord>()
        emp.brandDeals.forEach { d ->
            if (week >= d.endWeek) {
                endedDeals += d.copy(status = "Terminé")
            } else {
                stillActive += d
            }
        }
        emp = emp.copy(
            brandDeals = stillActive,
            brandHistory = (endedDeals + emp.brandHistory).take(40)
        )
        cur = cur.copy(empire = emp)

        // Posture drift every 4 weeks
        if (week % 4 == 0) {
            val posture = EmpireCatalog.PUBLIC_POSTURES.firstOrNull { it.id == cur.empire.publicPosture }
                ?: EmpireCatalog.PUBLIC_POSTURES.first()
            cur = adjustReputation6(
                cur,
                artistique = if (posture.artDelta > 0) 1 else 0,
                mediatique = posture.medDelta.coerceIn(-1, 1)
            )
        }

        // Executive board weekly salaries
        val bon = getExecutiveBonuses(cur.empire)
        if (bon.totalSalary > 0L) {
            cur = addFinanceEntry(cur, "Salaires Comité Exécutif (S$week)", "salary", -bon.totalSalary)
        }

        // Passive acquired catalog royalties
        val passiveRoy = cur.empire.rights.acquiredCatalogs.sumOf { it.weeklyYield }
        if (passiveRoy > 0L) {
            cur = addFinanceEntry(cur, "Royalties catalogues acquis (S$week)", "royalties", passiveRoy)
            cur = cur.copy(
                empire = cur.empire.copy(
                    rights = cur.empire.rights.copy(
                        totalRoyaltiesEarned = cur.empire.rights.totalRoyaltiesEarned + passiveRoy
                    )
                )
            )
        }

        // Deterministic gentle market shift
        val nextGenres = cur.empire.marketGenres.mapIndexed { idx, g ->
            val wave = ((week + idx * 3) % 5) - 2
            val trend = (wave + if (cur.empire.trendPushGenre == g.id) 2 else 0).coerceIn(-4, 6)
            val status = when {
                trend >= 3 -> "Émergent"
                trend >= 1 -> "En hausse"
                trend <= -2 -> "En déclin"
                else -> "Stable"
            }
            g.copy(trend = trend, status = status)
        }

        // Refresh deal offer if fewer than 4 pending
        val pendingCount = cur.empire.dealOffers.count { it.status == "pending" }
        val nextOffers = if (pendingCount < 4) {
            val brands = EmpireCatalog.BRAND_PARTNERS
            val pick = brands[(week + cur.empire.dealOffers.size) % brands.size]
            val offer = DealOfferRecord(
                id = "deal_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}",
                kind = "brand",
                brandId = pick.id,
                partner = pick.name,
                title = "${pick.sector} — Campagne S$week",
                amount = (pick.budget * (0.45 + min(0.9, cur.artist.fame / 100.0))).roundToLong(),
                durationWeeks = 6,
                obligations = pick.desc,
                week = week,
                endWeek = week + 6
            )
            (listOf(offer) + cur.empire.dealOffers).take(12)
        } else {
            cur.empire.dealOffers
        }

        // Occasional creative crisis every 5 weeks if none pending
        val nextCrisis = if (cur.empire.pendingCreativeCrisis == null && week % 5 == 0 && cur.songs.isNotEmpty()) {
            val deck = EmpireCatalog.CREATIVE_CRISIS_DECK
            val pick = deck[week % deck.size]
            CreativeCrisisActive(pick.id, pick.title, pick.severity, pick.desc, week)
        } else {
            cur.empire.pendingCreativeCrisis
        }

        cur = cur.copy(
            empire = cur.empire.copy(
                marketGenres = nextGenres,
                marketLastWeek = week,
                dealOffers = nextOffers,
                pendingCreativeCrisis = nextCrisis
            )
        )

        // Autonomous rival competition drift (fallback only when GlobalSimulationEngine is not yet initialized)
        if (!cur.globalSimulation.initialized) {
            cur = simulateIndustryCompetition(cur, isWeek = true)
        }

        return recomputeLegacyScore(cur)
    }

    /**
     * Weekly streaming royalties & audience growth simulation honoring DramaEngine stream multiplier,
     * GlobalSimulationEngine fan loyalty retention, and Empire executive bonuses.
     */
    fun simulateWeeklyStreams(state: AllStarzGameState, dramaStreamMult: Double): Pair<AllStarzGameState, Long> {
        val released = state.songs.filter { it.released }
        if (released.isEmpty()) return state to 0L

        val bon = getExecutiveBonuses(state.empire)
        val diff = DifficultyEngine.fromGame(state)
        val rights = state.empire.rights
        val ownerPct = (rights.ownedMasterPct * 0.65 + rights.ownedPublishingPct * 0.35) / 100.0
        val loyaltyRetention = 1.0 + (state.globalSimulation.playerPopularity.fanLoyalty / 450.0)
        var totalWeeklyStreams = 0L
        var runningState = state

        val updatedSongs = state.songs.map { song ->
            if (!song.released) return@map song
            val ageWeeks = max(1, state.artist.weeksActive - song.releaseWeek + 1)
            val lifecycle = when {
                ageWeeks <= 1 -> "sortie"
                ageWeeks <= 4 -> "croissance"
                ageWeeks <= 7 -> "pic"
                ageWeeks <= 14 -> "stabilisation"
                else -> "declin"
            }
            val lifeMult = when (lifecycle) {
                "sortie" -> 1.15
                "croissance" -> 1.38
                "pic" -> 1.55
                "stabilisation" -> 0.92 * loyaltyRetention
                else -> 0.56 * loyaltyRetention
            }
            val baseDemand = (song.quality * 14.0) + (state.artist.fans * 0.42) + (state.artist.hype * 22.0)
            val weekStreams = max(
                20L,
                (baseDemand * lifeMult * song.streamMultiplier * bon.streamMult * dramaStreamMult * diff.streamYieldMult * (0.88 + Random.nextDouble() * 0.24))
                    .roundToLong()
            )
            totalWeeklyStreams += weekStreams
            val nextTotal = song.totalStreams + weekStreams
            val weekSales = max(1L, weekStreams / 140L)
            val weekRev = max(1L, (weekStreams * STREAM_RATE_EURO * ownerPct * bon.revMult).roundToLong())
            val nextStreamHist = (song.streamHistory + weekStreams).takeLast(24)
            val nextSalesHist = (song.salesHistory + weekSales).takeLast(24)

            val sourceChannel = when {
                song.playlistAdds > 0 && weekStreams % 2L == 0L -> "playlist"
                song.radioAirplay > 400L -> "radio"
                else -> "streaming"
            }
            val (auditedSong, afterAud) = AudienceEngine.applyTrackListening(runningState, song, weekStreams, sourceChannel)
            runningState = afterAud

            auditedSong.copy(
                weeklyStreams = weekStreams,
                totalStreams = nextTotal,
                bestWeekStreams = max(song.bestWeekStreams, weekStreams),
                digitalSales = song.digitalSales + weekSales,
                revenueEarned = song.revenueEarned + weekRev,
                streamHistory = nextStreamHist,
                salesHistory = nextSalesHist,
                lifecyclePhase = lifecycle,
                certification = getCertificationLevel(nextTotal)
            )
        }

        val updatedProjects = state.projects.map { proj ->
            if (!proj.released) return@map proj
            val projTracks = updatedSongs.filter { it.id in proj.trackIds }
            if (projTracks.isEmpty()) return@map proj
            val pWeekStreams = projTracks.sumOf { it.weeklyStreams }
            val pWeekSales = max(1L, pWeekStreams / 120L)
            val pWeekRev = max(1L, (pWeekStreams * STREAM_RATE_EURO * ownerPct * bon.revMult).roundToLong())
            proj.copy(
                weeklyStreams = pWeekStreams,
                totalStreams = max(proj.totalStreams + pWeekStreams, projTracks.sumOf { it.totalStreams }),
                salesCount = proj.salesCount + pWeekSales,
                revenueEarned = proj.revenueEarned + pWeekRev,
                streamHistory = (proj.streamHistory + pWeekStreams).takeLast(24),
                salesHistory = (proj.salesHistory + pWeekSales).takeLast(24)
            )
        }

        val rawRoyalty = (totalWeeklyStreams * STREAM_RATE_EURO * ownerPct * bon.revMult).roundToLong()
        var next = runningState.copy(
            songs = updatedSongs,
            projects = updatedProjects
        )
        if (rawRoyalty > 0L) {
            next = MarketEngine.recordTransaction(
                state = next,
                label = "Royalties streaming Alltify (S${state.artist.weeksActive})",
                category = "streaming",
                amount = rawRoyalty,
                applyTaxOrFee = true,
                eventId = "streams_w${state.artist.weeksActive}",
                system = "EmpireEngine"
            )
        }
        return next to totalWeeklyStreams
    }

    fun simulateIndustryCompetition(state: AllStarzGameState, isWeek: Boolean): AllStarzGameState {
        if (state.rivals.isEmpty()) return state
        val chance = if (isWeek) 0.62 else 0.16
        if (Random.nextDouble() > chance) return state

        val updatedRivals = state.rivals.mapIndexed { idx, r ->
            if (idx != Random.nextInt(state.rivals.size)) return@mapIndexed r
            val growth = if (isWeek) (0.98 + Random.nextDouble() * 0.08) else (0.995 + Random.nextDouble() * 0.02)
            val addStreams = max(250L, ((r.fame * 1200 + 500) * (0.7 + Random.nextDouble() * 0.7)).roundToLong())
            val nextFans = max(0L, (r.fans * growth).roundToLong() + if (isWeek) Random.nextLong(10, 120) else 0L)
            r.copy(
                fans = nextFans,
                monthlyListeners = max(r.monthlyListeners, (r.monthlyListeners * growth).roundToLong()),
                totalStreams = r.totalStreams + addStreams
            )
        }

        // Occasionally spawn a debut artist starting strictly at 0 fame / 0 popularity
        val withDebut = if (isWeek && updatedRivals.size < 16 && Random.nextDouble() < 0.18) {
            val debutNames = listOf("Néo Rive", "Mina K", "Téo Lune", "Sacha Onde", "Inès Nuit", "Hugo Verre", "Klara B", "Liam Nord")
            val candidate = debutNames.firstOrNull { name -> updatedRivals.none { it.name == name } }
            if (candidate != null) {
                val handle = "@" + candidate.lowercase().replace(Regex("[^a-z0-9]"), "")
                updatedRivals + RivalArtistState(
                    id = "riv_${handle.drop(1)}",
                    name = candidate,
                    handle = handle,
                    genreId = listOf("pop", "urban", "rnb", "electro", "afrobeat").random(),
                    personality = listOf("spontanée", "ambitieux", "perfectionniste", "chaleureuse").random(),
                    fame = 0,
                    popularity = 0,
                    fans = 0L,
                    monthlyListeners = 0L,
                    totalStreams = 0L,
                    isDebut = true
                )
            } else updatedRivals
        } else updatedRivals

        return state.copy(rivals = withDebut)
    }
}
